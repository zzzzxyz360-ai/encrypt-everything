from __future__ import annotations

import argparse
import re
import signal
import subprocess
import sys
from dataclasses import dataclass

from rich.console import Console

from jarvis.utils import adb_cmd, get_logger, load_config


log = get_logger("jarvis.setup_coordinates")
console = Console()


@dataclass(frozen=True)
class AxisRange:
    code: int
    min: int
    max: int


_EVENT_RE = re.compile(r":\s*([0-9a-fA-F]{4})\s+([0-9a-fA-F]{4})\s+([0-9a-fA-F]{8})\s*$")


def _parse_wm_size(output: str) -> tuple[int, int]:
    override = re.search(r"Override size:\s*(\d+)x(\d+)", output)
    physical = re.search(r"Physical size:\s*(\d+)x(\d+)", output)
    m = override or physical
    if not m:
        raise ValueError(f"Could not parse `wm size` output:\n{output}")
    return int(m.group(1)), int(m.group(2))


def _parse_axis_ranges(getevent_lp_output: str) -> tuple[AxisRange | None, AxisRange | None]:
    def find_range(code_hex: str) -> tuple[int, int] | None:
        # Examples:
        #   ABS_MT_POSITION_X (0035): value 0, min 0, max 1079, fuzz 0, flat 0, resolution 0
        #   0035: value 0, min 0, max 1080, fuzz 0, flat 0, resolution 0
        rx = re.compile(rf"\b{code_hex}\b.*?\bmin\b\s*(-?\d+).*?\bmax\b\s*(\d+)", re.IGNORECASE)
        for line in getevent_lp_output.splitlines():
            m = rx.search(line)
            if m:
                return int(m.group(1)), int(m.group(2))
        return None

    # Prefer multi-touch position codes; fall back to ABS_X/ABS_Y.
    x = find_range("0035")
    y = find_range("0036")
    if x and y:
        return AxisRange(0x0035, x[0], x[1]), AxisRange(0x0036, y[0], y[1])

    x = find_range("0000")
    y = find_range("0001")
    if x and y:
        return AxisRange(0x0000, x[0], x[1]), AxisRange(0x0001, y[0], y[1])

    return None, None


def _to_signed_32(v: int) -> int:
    if v >= 0x80000000:
        return v - 0x100000000
    return v


def _normalize(raw: int, axis: AxisRange | None, screen_dim: int) -> int:
    if axis is None or axis.max == axis.min:
        # Many devices already report pixel coordinates; clamp to screen bounds.
        return max(0, min(screen_dim - 1, int(raw)))

    scaled = (raw - axis.min) / (axis.max - axis.min)
    px = int(round(scaled * (screen_dim - 1)))
    return max(0, min(screen_dim - 1, px))


def _is_target_connected(adb_devices_output: str, target: str) -> bool:
    for line in adb_devices_output.splitlines():
        if not line.strip() or line.startswith("List of devices"):
            continue
        parts = line.split()
        if len(parts) >= 2 and parts[0] == target and parts[1] == "device":
            return True
    return False


def ensure_wireless_adb_connection(host: str, port: int, timeout_s: float) -> str:
    target = f"{host}:{port}"

    adb_cmd(["start-server"], timeout_s=timeout_s, check=False)

    out = adb_cmd(["devices"], timeout_s=timeout_s).stdout
    if _is_target_connected(out, target):
        return target

    log.info("Connecting to %s via wireless ADB...", target)
    adb_cmd(["connect", target], timeout_s=timeout_s, check=False)

    out = adb_cmd(["devices"], timeout_s=timeout_s).stdout
    if not _is_target_connected(out, target):
        raise RuntimeError(
            "Wireless ADB connection failed. "
            f"Expected to see {target} in `adb devices` output.\n\n{out}"
        )

    return target


def stream_tap_coordinates(
    *,
    target: str,
    screen_w: int,
    screen_h: int,
    x_axis: AxisRange | None,
    y_axis: AxisRange | None,
    command_timeout_s: float,
) -> None:
    console.print("Listening for taps. Press Ctrl+C to stop.")
    console.print("Output format: X Y (pixels)")

    proc = subprocess.Popen(
        ["adb", "-s", target, "shell", "getevent", "-lt"],
        stdout=subprocess.PIPE,
        stderr=subprocess.STDOUT,
        text=True,
        bufsize=1,
    )

    last_x_raw: int | None = None
    last_y_raw: int | None = None
    release_pending = False

    try:
        assert proc.stdout is not None
        for line in proc.stdout:
            line = line.rstrip("\n")
            m = _EVENT_RE.search(line)
            if not m:
                continue

            etype = int(m.group(1), 16)
            code = int(m.group(2), 16)
            value = _to_signed_32(int(m.group(3), 16))

            # Touch end signals
            if etype == 1 and code == 0x014A and value == 0:  # KEY BTN_TOUCH up
                release_pending = True
            if etype == 3 and code == 0x0039 and value == -1:  # ABS_MT_TRACKING_ID end
                release_pending = True

            # Position updates
            if x_axis is not None and code == x_axis.code:
                last_x_raw = value
            elif x_axis is None and code in (0x0035, 0x0000):
                last_x_raw = value

            if y_axis is not None and code == y_axis.code:
                last_y_raw = value
            elif y_axis is None and code in (0x0036, 0x0001):
                last_y_raw = value

            # Report boundary. Print once we have a full tap.
            if etype == 0 and code == 0 and value == 0 and release_pending:
                release_pending = False
                if last_x_raw is None or last_y_raw is None:
                    continue

                x = _normalize(last_x_raw, x_axis, screen_w)
                y = _normalize(last_y_raw, y_axis, screen_h)
                sys.stdout.write(f"{x} {y}\n")
                sys.stdout.flush()

    except KeyboardInterrupt:
        pass
    finally:
        try:
            proc.send_signal(signal.SIGINT)
        except Exception:
            pass
        try:
            proc.terminate()
        except Exception:
            pass
        try:
            proc.wait(timeout=command_timeout_s)
        except Exception:
            proc.kill()


def main() -> int:
    parser = argparse.ArgumentParser(description="Capture tap coordinates from an Android device via wireless ADB")
    parser.add_argument("--config", default=None, help="Path to config JSON (defaults to config/config.json)")
    args = parser.parse_args()

    cfg = load_config(args.config)
    adb_cfg = cfg.get("adb", {})

    host = str(adb_cfg.get("host", "127.0.0.1"))
    port = int(adb_cfg.get("port", 5555))
    connect_timeout_s = float(adb_cfg.get("connect_timeout_s", 10))
    command_timeout_s = float(adb_cfg.get("command_timeout_s", 30))
    getevent_timeout_s = float(adb_cfg.get("getevent_timeout_s", 30))

    target = ensure_wireless_adb_connection(host, port, connect_timeout_s)
    log.info("Connected: %s", target)

    wm_out = adb_cmd(["-s", target, "shell", "wm", "size"], timeout_s=command_timeout_s).stdout
    screen_w, screen_h = _parse_wm_size(wm_out)
    log.info("Screen size: %sx%s", screen_w, screen_h)

    try:
        getevent_lp = adb_cmd(
            ["-s", target, "shell", "getevent", "-lp"],
            timeout_s=getevent_timeout_s,
            check=False,
        ).stdout
    except subprocess.TimeoutExpired:
        log.warning("Timed out while running `adb shell getevent -lp`; axis ranges will be inferred.")
        getevent_lp = ""

    x_axis, y_axis = _parse_axis_ranges(getevent_lp)
    if x_axis and y_axis:
        log.info("Touch ranges: X[%s..%s] Y[%s..%s]", x_axis.min, x_axis.max, y_axis.min, y_axis.max)
    else:
        log.warning("Could not detect touch axis ranges; printing clamped raw values.")

    stream_tap_coordinates(
        target=target,
        screen_w=screen_w,
        screen_h=screen_h,
        x_axis=x_axis,
        y_axis=y_axis,
        command_timeout_s=command_timeout_s,
    )

    return 0


if __name__ == "__main__":
    raise SystemExit(main())
