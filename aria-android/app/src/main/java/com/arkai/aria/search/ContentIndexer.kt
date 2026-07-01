package com.arkai.aria.search

import android.content.Context
import android.provider.ContactsContract
import android.util.Log
import com.arkai.aria.data.db.dao.ContentIndexDao
import com.arkai.aria.data.db.entities.ContentIndexEntity
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Content Indexer — Builds and maintains an on-device search index.
 *
 * Indexes:
 * - Contacts (name, phone, email, organization)
 * - Apps (installed app labels + package names)
 * - Past conversations (searchable chat history)
 *
 * The index lives in Room's content_index table with FTS-style
 * keyword search. This enables the agent to quickly resolve
 * "message my boss" → find contact by relationship context.
 *
 * Sprint 8+: Add file indexing and semantic embeddings.
 */
@Singleton
class ContentIndexer @Inject constructor(
    @ApplicationContext private val context: Context,
    private val contentIndexDao: ContentIndexDao,
) {
    companion object {
        private const val TAG = "ContentIndexer"
    }

    /**
     * Full re-index of all content sources.
     * Call after onboarding or periodically from WorkManager.
     */
    suspend fun reindexAll() {
        Log.i(TAG, "Starting full content re-index...")

        val startTime = System.currentTimeMillis()
        var totalIndexed = 0

        totalIndexed += indexContacts()
        totalIndexed += indexApps()

        val elapsed = System.currentTimeMillis() - startTime
        Log.i(TAG, "Re-index complete: $totalIndexed items in ${elapsed}ms")
    }

    /**
     * Index all contacts from the Contacts Provider.
     */
    suspend fun indexContacts(): Int {
        return try {
            val entries = mutableListOf<ContentIndexEntity>()

            val cursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                ),
                null, null, null,
            )

            cursor?.use {
                while (it.moveToNext()) {
                    val contactId = it.getString(0)
                    val name = it.getString(1) ?: continue
                    val phone = it.getString(2) ?: ""

                    entries.add(
                        ContentIndexEntity(
                            contentType = "contact",
                            sourceId = "contact_$contactId",
                            title = name,
                            snippet = phone,
                            keywords = "$name $phone".lowercase(),
                            sourceApp = "contacts",
                        )
                    )
                }
            }

            // Also index emails
            val emailCursor = context.contentResolver.query(
                ContactsContract.CommonDataKinds.Email.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Email.CONTACT_ID,
                    ContactsContract.CommonDataKinds.Email.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Email.ADDRESS,
                ),
                null, null, null,
            )

            emailCursor?.use {
                while (it.moveToNext()) {
                    val contactId = it.getString(0)
                    val name = it.getString(1) ?: continue
                    val email = it.getString(2) ?: ""

                    entries.add(
                        ContentIndexEntity(
                            contentType = "contact_email",
                            sourceId = "email_$contactId",
                            title = name,
                            snippet = email,
                            keywords = "$name $email".lowercase(),
                            sourceApp = "contacts",
                        )
                    )
                }
            }

            contentIndexDao.insertAll(entries)
            Log.d(TAG, "Indexed ${entries.size} contacts")
            entries.size
        } catch (e: SecurityException) {
            Log.w(TAG, "Contacts permission not granted")
            0
        } catch (e: Exception) {
            Log.e(TAG, "Failed to index contacts", e)
            0
        }
    }

    /**
     * Index all installed apps.
     */
    suspend fun indexApps(): Int {
        return try {
            val pm = context.packageManager
            val apps = pm.getInstalledApplications(0)

            val entries = apps.mapNotNull { appInfo ->
                val label = pm.getApplicationLabel(appInfo).toString()
                if (label.isBlank()) return@mapNotNull null

                ContentIndexEntity(
                    contentType = "app",
                    sourceId = appInfo.packageName,
                    title = label,
                    snippet = appInfo.packageName,
                    keywords = "$label ${appInfo.packageName}".lowercase(),
                    sourceApp = "system",
                )
            }

            contentIndexDao.insertAll(entries)
            Log.d(TAG, "Indexed ${entries.size} apps")
            entries.size
        } catch (e: Exception) {
            Log.e(TAG, "Failed to index apps", e)
            0
        }
    }

    /**
     * Search the content index with a query.
     * Returns matching entries ranked by relevance.
     */
    suspend fun search(query: String, limit: Int = 20): List<ContentIndexEntity> {
        if (query.isBlank()) return emptyList()
        return contentIndexDao.search("%${query.lowercase()}%", limit)
    }

    /**
     * Search within a specific content type.
     */
    suspend fun searchByType(query: String, type: String, limit: Int = 10): List<ContentIndexEntity> {
        return contentIndexDao.searchByType("%${query.lowercase()}%", type, limit)
    }

    /**
     * Get index statistics.
     */
    suspend fun getStats(): Map<String, Int> {
        val all = contentIndexDao.getAll()
        return all.groupBy { it.contentType }.mapValues { it.value.size }
    }
}
