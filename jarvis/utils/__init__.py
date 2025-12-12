from __future__ import annotations

import json
import logging
import os
import subprocess
from pathlib import Path
from typing import Any, Iterable, Mapping, Sequence

try:
    from rich.logging import RichHandler
except Exception:  # pragma: no cover
    RichHandler = None


PROJECT_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_CONFIG_DIR = PROJECT_ROOT / "config"
DEFAULT_CONFIG_PATH = DEFAULT_CONFIG_DIR / "config.json"
DEFAULT_CONFIG_EXAMPLE_PATH = DEFAULT_CONFIG_DIR / "config.example.json"


class CommandError(RuntimeError):
    pass


_LOGGER_CONFIGURED = False


def get_logger(name: str = "jarvis", level: int = logging.INFO) -> logging.Logger:
    global _LOGGER_CONFIGURED

    logger = logging.getLogger(name)

    if not _LOGGER_CONFIGURED:
        handlers: list[logging.Handler] = []
        if RichHandler is not None:
            handlers.append(
                RichHandler(
                    rich_tracebacks=True,
                    show_time=True,
                    show_level=True,
                    show_path=False,
                )
            )
            logging.basicConfig(
                level=level,
                format="%(message)s",
                datefmt="[%X]",
                handlers=handlers,
            )
        else:  # pragma: no cover
            logging.basicConfig(
                level=level,
                format="%(asctime)s %(levelname)s %(name)s: %(message)s",
            )

        _LOGGER_CONFIGURED = True

    logger.setLevel(level)
    return logger


def load_config(config_path: str | Path | None = None) -> dict[str, Any]:
    """Load config JSON.

    Priority:
      1) explicit config_path
      2) $JARVIS_CONFIG
      3) config/config.json
      4) config/config.example.json
    """

    if config_path is None:
        env_path = os.environ.get("JARVIS_CONFIG")
        if env_path:
            config_path = Path(env_path)
        else:
            config_path = DEFAULT_CONFIG_PATH if DEFAULT_CONFIG_PATH.exists() else DEFAULT_CONFIG_EXAMPLE_PATH

    config_path = Path(config_path)
    with config_path.open("r", encoding="utf-8") as f:
        return json.load(f)


def run_cmd(
    cmd: Sequence[str],
    *,
    timeout_s: float | None = None,
    check: bool = True,
    env: Mapping[str, str] | None = None,
    cwd: str | Path | None = None,
) -> subprocess.CompletedProcess[str]:
    try:
        return subprocess.run(
            list(cmd),
            text=True,
            capture_output=True,
            timeout=timeout_s,
            check=check,
            env=None if env is None else dict(env),
            cwd=None if cwd is None else str(cwd),
        )
    except subprocess.CalledProcessError as e:  # pragma: no cover
        raise CommandError(
            f"Command failed ({e.returncode}): {' '.join(cmd)}\nSTDOUT:\n{e.stdout}\nSTDERR:\n{e.stderr}"
        ) from e


def adb_cmd(
    args: Iterable[str],
    *,
    timeout_s: float | None = None,
    check: bool = True,
) -> subprocess.CompletedProcess[str]:
    return run_cmd(["adb", *list(args)], timeout_s=timeout_s, check=check)


def adb_shell(
    command: str,
    *,
    timeout_s: float | None = None,
    check: bool = True,
) -> subprocess.CompletedProcess[str]:
    return adb_cmd(["shell", command], timeout_s=timeout_s, check=check)
