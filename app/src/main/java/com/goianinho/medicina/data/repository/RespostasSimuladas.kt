package com.goianinho.medicina.data.repository

import com.goianinho.medicina.ui.chat.nomeDoMedicoChat
import com.goianinho.medicina.data.model.StatusDocumento

private typealias Gatilho = Pair<(String) -> Boolean, (RespostasSimuladas.Contexto) -> RespostasSimuladas.Resposta>

// A "IA" simulada do Goianinho (RN-03 e RN-04): lista fixa "gatilho -> resposta".
// Os textos são fixos; o Contexto só escolhe a variante e preenche nomes e números,
// para a resposta não contradizer os dados reais do app.
// No futuro, a IA real entra só aqui dentro (recebendo o mesmo Contexto).
object RespostasSimuladas {

    data class Resposta(val texto: String, val fonte: String = "")

    // Dados simples do momento do envio (sem tipos do Firebase).
    // Os campos de fonte (ultimoExame*, documentoPendente, proximoPacienteDocumento) só
    // podem trazer documento já revisado para o paciente (RN-05); o médico pode citar pendente.
    data class Contexto(
        // false = o contexto não carregou: respostas que dependem de dados dizem isso (C-05)
        val disponivel: Boolean = true,
        // Paciente
        val nomeMedico: String = "",
        val ultimoExameNome: String = "",
        val ultimoExameStatus: String = "",   // StatusDocumento.*; vazio = nenhum exame
        val proximaConsulta: String = "",     // texto já formatado, ex.: "Qui, 24/10 às 09:30"
        // Médico
        val pendentes: Int = 0,
        val documentoPendente: String = "",
        val proximoPacienteNome: String = "",
        val proximoPacienteHora: String = "",
        val proximoPacienteDocumento: String = ""
    )

    const val CONTEXTO_INDISPONIVEL = "Não consegui carregar seus dados agora. Tente de novo em instantes."

    // Contador simulado de pacientes sem resposta (spec §10)
    const val PACIENTES_SEM_RESPOSTA = 1

    // Cada gatilho tem uma lista de variações; vale a primeira lista que combinar.
    private fun contem(vararg palavras: String): (String) -> Boolean =
        { m -> palavras.any { m.contains(it, ignoreCase = true) } }

    // Palavra inteira com lookarounds Unicode; nunca \b (no JDK 21 não casa "Olá!")
    private fun palavraInteira(vararg palavras: String): (String) -> Boolean {
        val regex = Regex("(?<![\\p{L}\\d])(${palavras.joinToString("|")})(?![\\p{L}\\d])", RegexOption.IGNORE_CASE)
        return { m -> regex.containsMatchIn(m) }
    }

    private val ehOi = palavraInteira("oi", "olá", "ola")
    private val ehDor = palavraInteira("dor", "dores")

    private val gatilhosPaciente: List<Gatilho> = listOf(
        contem("exame") to { c -> if (!c.disponivel) indisponivel() else respostaExamePaciente(c) },
        ehDor to { _ ->
            Resposta(
                "Sinto muito que você esteja com dor. Não consigo avaliar o que é: " +
                    "fale com o seu médico. Se for forte ou piorar, procure um pronto-atendimento " +
                    "ou ligue 192 (SAMU) — é urgência."
            )
        },
        contem("consulta") to { c ->
            if (!c.disponivel) {
                indisponivel()
            } else if (c.proximaConsulta.isNotBlank()) {
                Resposta(
                    "Sua próxima consulta é ${c.proximaConsulta}. " +
                        "Para marcar outra, escolha um horário livre na aba Agenda."
                )
            } else {
                Resposta(
                    "Os horários livres ${medicoOuGenerico(c.nomeMedico, "do")} estão na aba Agenda: " +
                        "escolha o dia e toque no horário."
                )
            }
        },
        contem("horário", "horario") to { _ ->
            Resposta("Os horários livres estão na aba Agenda: escolha o dia e toque no horário.")
        },
        ehOi to { c ->
            Resposta(
                "Oi! Sou o assistente ${medicoOuGenerico(c.nomeMedico, "do")}. " +
                    "Posso ajudar com exames, consultas e horários."
            )
        }
    )

    private val respostaPadraoPaciente = Resposta(
        "Entendi. Vou organizar isso e te aviso. Qualquer decisão clínica fica com o seu médico."
    )

    private val gatilhosMedico: List<Gatilho> = listOf(
        contem("próximo paciente", "proximo paciente") to { c -> if (!c.disponivel) indisponivel() else respostaProximoPaciente(c) },
        contem("pendências", "pendencias") to { c -> if (!c.disponivel) indisponivel() else respostaPendencias(c) },
        ehOi to { _ ->
            Resposta("Olá! Sou o seu assistente. Posso mostrar o próximo paciente ou as pendências do dia.")
        }
    )

    private val respostaPadraoMedico = Resposta(
        "Entendi. Posso mostrar o próximo paciente ou as pendências do dia."
    )

    private const val LEMBRETE_MEDICO = " Lembrete: só o médico confirma o resultado."

    private fun indisponivel() = Resposta(CONTEXTO_INDISPONIVEL)

    private fun respostaExamePaciente(c: Contexto): Resposta {
        val nome = c.ultimoExameNome
        return when {
            nome.isBlank() || c.ultimoExameStatus.isBlank() -> Resposta(
                "Para enviar um exame, use a aba Documentos. Eu organizo os pontos principais " +
                    "e o seu médico revisa.$LEMBRETE_MEDICO"
            )
            c.ultimoExameStatus == StatusDocumento.CONFIRMADO || c.ultimoExameStatus == StatusDocumento.CORRIGIDO -> Resposta(
                "${medicoOuGenerico(c.nomeMedico, "O")} já revisou o resumo de $nome. " +
                    "Veja o resultado na aba Documentos, onde também pode enviar outro.$LEMBRETE_MEDICO",
                fonte = "$nome · pág. 1, linhas 8–14"
            )
            else -> Resposta(
                "Seu exame $nome já está com ${medicoOuGenerico(c.nomeMedico, "o")} para revisão. " +
                    "Para enviar outro, use a aba Documentos.$LEMBRETE_MEDICO"
            )
        }
    }

    private fun respostaProximoPaciente(c: Contexto): Resposta {
        if (c.proximoPacienteHora.isBlank() && c.proximoPacienteNome.isBlank()) {
            return Resposta("Você não tem mais consultas hoje.")
        }
        val paciente = c.proximoPacienteNome.ifBlank { "um paciente" }
        val inicio = "Seu próximo paciente é $paciente às ${c.proximoPacienteHora}. "
        return if (c.proximoPacienteDocumento.isNotBlank()) {
            Resposta(
                inicio + "Há um resumo aguardando sua confirmação — a avaliação é sua.",
                fonte = "${c.proximoPacienteDocumento} · pág. 1, linha 12"
            )
        } else {
            Resposta(inicio + "Sem exames novos para revisar.")
        }
    }

    private fun respostaPendencias(c: Contexto): Resposta {
        val fonte = if (c.documentoPendente.isNotBlank()) {
            "${c.documentoPendente} · pág. 1, linhas 8–14"
        } else ""
        return when (c.pendentes) {
            0 -> Resposta("Nada pendente: nenhum resumo aguardando sua confirmação.")
            1 -> Resposta(
                "Você tem 1 resumo de exame aguardando sua confirmação na aba Revisões.",
                fonte = fonte
            )
            else -> Resposta(
                "Você tem ${c.pendentes} resumos de exame aguardando sua confirmação na aba Revisões.",
                fonte = fonte
            )
        }
    }

    // "o Dr. X" / "do Dr. X" / "O Dr. X"; sem nome: "o seu médico" / "do seu médico" / "O seu médico"
    private fun medicoOuGenerico(nome: String, artigo: String): String {
        val medico = if (nome.isBlank()) "seu médico" else nomeDoMedicoChat(nome)
        return "$artigo $medico"
    }

    fun gerarResposta(
        mensagem: String,
        perfil: String = "paciente",
        contexto: Contexto = Contexto()
    ): Resposta {
        val medico = perfil == "medico"
        val gatilhos = if (medico) gatilhosMedico else gatilhosPaciente
        val padrao = if (medico) respostaPadraoMedico else respostaPadraoPaciente
        return gatilhos.firstOrNull { (combina, _) -> combina(mensagem) }?.second?.invoke(contexto) ?: padrao
    }
}
