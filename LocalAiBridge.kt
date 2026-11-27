package com.nexora.ai

import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.contents.Contents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Local on-device language model bridge.
 * A compatible .litertlm model must be selected by the user from device storage.
 */
class LocalAiBridge {
    interface Callback { fun done(text: String?, error: String?) }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    fun load(modelPath: String, callback: Callback) {
        scope.launch {
            try {
                val newEngine = Engine(
                    EngineConfig(
                        modelPath = modelPath,
                        backend = Backend.CPU()
                    )
                )
                newEngine.initialize()
                val newConversation = newEngine.createConversation(
                    ConversationConfig(
                        systemInstruction = Contents.of(
                            "أنت NEXORA، مساعد افتراضي ودود ومحترم. أجب بالعربية بوضوح واختصار، وساعد في التعلم والأسئلة العامة. لا تدّع أنك إنسان."
                        )
                    )
                )
                engine = newEngine
                conversation = newConversation
                withContext(Dispatchers.Main) { callback.done("تم تحميل نموذج الذكاء الاصطناعي محلياً.", null) }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) { callback.done(null, t.message ?: "تعذر تحميل النموذج") }
            }
        }
    }

    fun send(message: String, callback: Callback) {
        scope.launch {
            try {
                val active = conversation ?: throw IllegalStateException("حمّل نموذج .litertlm أولاً")
                val answer = active.sendMessage(message).text
                withContext(Dispatchers.Main) { callback.done(answer, null) }
            } catch (t: Throwable) {
                withContext(Dispatchers.Main) { callback.done(null, t.message ?: "حدث خطأ أثناء الرد") }
            }
        }
    }
}
