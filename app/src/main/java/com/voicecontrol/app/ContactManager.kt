package com.voicecontrol.app

import android.content.Context
import android.provider.ContactsContract
import android.util.Log

data class Contact(
    val id: String,
    val name: String,
    val phoneNumber: String,
    val email: String = ""
)

class ContactManager(private val context: Context) {
    private val tag = "ContactManager"

    fun getContactByName(name: String): Contact? {
        return try {
            val contentResolver = context.contentResolver
            val projection = arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
            )

            val selection = "${ContactsContract.Contacts.DISPLAY_NAME} LIKE ?"
            val selectionArgs = arrayOf("%$name%")

            val cursor = contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )

            cursor?.use {
                if (it.moveToFirst()) {
                    val contactId = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
                    val contactName = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME))
                    val hasPhone = it.getInt(it.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER))

                    var phoneNumber = ""
                    var email = ""

                    if (hasPhone > 0) {
                        phoneNumber = getPhoneNumber(contactId)
                    }
                    email = getEmail(contactId)

                    Contact(contactId, contactName, phoneNumber, email)
                } else {
                    null
                }
            }
        } catch (e: Exception) {
            Log.e(tag, "Error getting contact by name", e)
            null
        }
    }

    fun getAllContacts(): List<Contact> {
        return try {
            val contacts = mutableListOf<Contact>()
            val contentResolver = context.contentResolver

            val projection = arrayOf(
                ContactsContract.Contacts._ID,
                ContactsContract.Contacts.DISPLAY_NAME,
                ContactsContract.Contacts.HAS_PHONE_NUMBER
            )

            val cursor = contentResolver.query(
                ContactsContract.Contacts.CONTENT_URI,
                projection,
                null,
                null,
                ContactsContract.Contacts.DISPLAY_NAME
            )

            cursor?.use {
                while (it.moveToNext()) {
                    val contactId = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts._ID))
                    val contactName = it.getString(it.getColumnIndexOrThrow(ContactsContract.Contacts.DISPLAY_NAME))
                    val hasPhone = it.getInt(it.getColumnIndexOrThrow(ContactsContract.Contacts.HAS_PHONE_NUMBER))

                    var phoneNumber = ""
                    var email = ""

                    if (hasPhone > 0) {
                        phoneNumber = getPhoneNumber(contactId)
                    }
                    email = getEmail(contactId)

                    if (phoneNumber.isNotEmpty() || email.isNotEmpty()) {
                        contacts.add(Contact(contactId, contactName, phoneNumber, email))
                    }
                }
            }

            contacts
        } catch (e: Exception) {
            Log.e(tag, "Error getting all contacts", e)
            emptyList()
        }
    }

    private fun getPhoneNumber(contactId: String): String {
        return try {
            val contentResolver = context.contentResolver
            val projection = arrayOf(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val selection = "${ContactsContract.CommonDataKinds.Phone.CONTACT_ID} = ?"
            val selectionArgs = arrayOf(contactId)

            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )

            cursor?.use {
                if (it.moveToFirst()) {
                    it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Phone.NUMBER))
                } else {
                    ""
                }
            } ?: ""
        } catch (e: Exception) {
            Log.e(tag, "Error getting phone number", e)
            ""
        }
    }

    private fun getEmail(contactId: String): String {
        return try {
            val contentResolver = context.contentResolver
            val projection = arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS)
            val selection = "${ContactsContract.CommonDataKinds.Email.CONTACT_ID} = ?"
            val selectionArgs = arrayOf(contactId)

            val cursor = contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                null
            )

            cursor?.use {
                if (it.moveToFirst()) {
                    it.getString(it.getColumnIndexOrThrow(ContactsContract.CommonDataKinds.Email.ADDRESS))
                } else {
                    ""
                }
            } ?: ""
        } catch (e: Exception) {
            Log.e(tag, "Error getting email", e)
            ""
        }
    }

    fun findSimilarContact(query: String): Contact? {
        return getAllContacts().find { contact ->
            contact.name.contains(query, ignoreCase = true)
        }
    }
}
