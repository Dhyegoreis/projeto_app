package com.goianinho.medicina.ui.documentos

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// A foto já é JPEG: grava os bytes como estão, sem recomprimir.

// API 29+: Downloads/Goianinho via MediaStore (sem pedir permissão de armazenamento)
@RequiresApi(29)
internal suspend fun salvarEmDownloads(context: Context, bytes: ByteArray, nomeDoDocumento: String): Result<Unit> =
    withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val valores = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, nomeDeArquivoSeguro(nomeDoDocumento))
                put(MediaStore.Downloads.MIME_TYPE, "image/jpeg")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/Goianinho")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, valores)
                ?: error("MediaStore não criou o arquivo")
            try {
                resolver.openOutputStream(uri)?.use { it.write(bytes) } ?: error("Sem saída para o arquivo")
                resolver.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
            } catch (e: Exception) {
                resolver.delete(uri, null, null)   // não deixa arquivo pela metade
                throw e
            }
            Unit
        }
    }

// API 26–28: o usuário escolhe onde salvar (CreateDocument) e gravamos no Uri devolvido
internal suspend fun salvarEmUri(context: Context, uri: Uri, bytes: ByteArray): Result<Unit> =
    withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                ?: error("Sem saída para o arquivo")
            Unit
        }
    }
