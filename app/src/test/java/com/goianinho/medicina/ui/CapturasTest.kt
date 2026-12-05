package com.goianinho.medicina.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.goianinho.medicina.ui.comum.visual.PreviewComponentes
import com.goianinho.medicina.ui.chat.ChatMedicoFonte13Preview
import com.goianinho.medicina.ui.chat.ChatMedicoPreview
import com.goianinho.medicina.ui.chat.ChatPacienteFonte13Preview
import com.goianinho.medicina.ui.chat.ChatPacientePreview
import com.goianinho.medicina.ui.comum.visual.FaixaDeDiasMarcasPreview
import com.goianinho.medicina.ui.agenda.AgendaPacienteFonte13Preview
import com.goianinho.medicina.ui.agenda.AgendaPacienteNomeLongoPreview
import com.goianinho.medicina.ui.agenda.AgendaPacienteSelecionadoPreview
import com.goianinho.medicina.ui.agenda.AgendaPacienteSemHorariosPreview
import com.goianinho.medicina.ui.documentos.DocumentosAguardandoPreview
import com.goianinho.medicina.ui.documentos.DocumentosConfirmadoPreview
import com.goianinho.medicina.ui.documentos.DocumentosCorrigidoPreview
import com.goianinho.medicina.ui.documentos.DocumentosFonte13Preview
import com.goianinho.medicina.ui.documentos.DocumentosVazioPreview
import com.goianinho.medicina.ui.documentos.RevisaoFonte13Preview
import com.goianinho.medicina.ui.documentos.RevisaoNomeLongoPreview
import com.goianinho.medicina.ui.documentos.RevisaoPreview
import com.goianinho.medicina.ui.documentos.RevisaoVazioPreview
import com.goianinho.medicina.ui.home.BarraInferiorPreview
import com.goianinho.medicina.ui.home.HomeMedicoFonte13Preview
import com.goianinho.medicina.ui.home.HomeMedicoNomeLongoPreview
import com.goianinho.medicina.ui.home.HomeMedicoPreview
import com.goianinho.medicina.ui.home.HomeMedicoSemConsultaPreview
import com.goianinho.medicina.ui.home.HomePacienteFonte13Preview
import com.goianinho.medicina.ui.home.HomePacienteNomeLongoPreview
import com.goianinho.medicina.ui.home.HomePacientePreview
import com.goianinho.medicina.ui.login.CadastroPreview
import com.goianinho.medicina.ui.login.LoginPreview
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w390dp-h844dp-xxhdpi", sdk = [35], application = android.app.Application::class)
class CapturasTest {
    @Test
    @Config(qualifiers = "w390dp-h2400dp-xxhdpi")
    fun componentes() = captureRoboImage("build/outputs/roborazzi/00-componentes.png") {
        PreviewComponentes()
    }

    @Test
    @Config(qualifiers = "w390dp-h200dp-xxhdpi")
    fun barra() = captureRoboImage("build/outputs/roborazzi/00-barra.png") {
        BarraInferiorPreview()
    }

    @Test
    fun login() = captureRoboImage("build/outputs/roborazzi/01-login.png") { LoginPreview() }

    @Test
    fun cadastro() = captureRoboImage("build/outputs/roborazzi/01b-cadastro.png") { CadastroPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun loginFonte13() = captureRoboImage("build/outputs/roborazzi/01c-login-fonte1.3.png") { LoginPreview() }

    @Test
    fun inicioPaciente() = captureRoboImage("build/outputs/roborazzi/02-inicio-paciente.png") { HomePacientePreview() }

    @Test
    fun inicioPacienteNomeLongo() = captureRoboImage("build/outputs/roborazzi/02b-inicio-paciente-nome-longo.png") { HomePacienteNomeLongoPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun inicioPacienteFonte13() = captureRoboImage("build/outputs/roborazzi/02c-inicio-paciente-fonte1.3.png") { HomePacienteFonte13Preview() }

    @Test
    fun inicioMedico() = captureRoboImage("build/outputs/roborazzi/06-inicio-medico.png") { HomeMedicoPreview() }

    @Test
    fun inicioMedicoSemConsulta() = captureRoboImage("build/outputs/roborazzi/06b-inicio-medico-sem-consulta.png") { HomeMedicoSemConsultaPreview() }

    @Test
    fun inicioMedicoNomeLongo() = captureRoboImage("build/outputs/roborazzi/06c-inicio-medico-nome-longo.png") { HomeMedicoNomeLongoPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun inicioMedicoFonte13() = captureRoboImage("build/outputs/roborazzi/06d-inicio-medico-fonte1.3.png") { HomeMedicoFonte13Preview() }

    @Test
    fun chatPaciente() = captureRoboImage("build/outputs/roborazzi/03-chat-paciente.png") { ChatPacientePreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun chatPacienteFonte13() = captureRoboImage("build/outputs/roborazzi/03b-chat-paciente-fonte1.3.png") { ChatPacienteFonte13Preview() }

    @Test
    fun chatMedico() = captureRoboImage("build/outputs/roborazzi/07-chat-medico.png") { ChatMedicoPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun chatMedicoFonte13() = captureRoboImage("build/outputs/roborazzi/07b-chat-medico-fonte1.3.png") { ChatMedicoFonte13Preview() }

    @Test
    fun documentosAguardando() = captureRoboImage("build/outputs/roborazzi/04-documentos.png") { DocumentosAguardandoPreview() }

    @Test
    fun documentosConfirmado() = captureRoboImage("build/outputs/roborazzi/04b-documentos-confirmado.png") { DocumentosConfirmadoPreview() }

    @Test
    fun documentosCorrigido() = captureRoboImage("build/outputs/roborazzi/04c-documentos-corrigido.png") { DocumentosCorrigidoPreview() }

    @Test
    fun documentosVazio() = captureRoboImage("build/outputs/roborazzi/04d-documentos-vazio.png") { DocumentosVazioPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun documentosFonte13() = captureRoboImage("build/outputs/roborazzi/04e-documentos-fonte1.3.png") { DocumentosFonte13Preview() }

    @Test
    fun revisao() = captureRoboImage("build/outputs/roborazzi/08-revisao.png") { RevisaoPreview() }

    @Test
    fun revisaoVazio() = captureRoboImage("build/outputs/roborazzi/08b-revisao-vazio.png") { RevisaoVazioPreview() }

    @Test
    fun revisaoNomeLongo() = captureRoboImage("build/outputs/roborazzi/08c-revisao-nome-longo.png") { RevisaoNomeLongoPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun revisaoFonte13() = captureRoboImage("build/outputs/roborazzi/08d-revisao-fonte1.3.png") { RevisaoFonte13Preview() }

    @Test
    fun agenda() = captureRoboImage("build/outputs/roborazzi/05-agenda.png") { AgendaPacienteSelecionadoPreview() }

    @Test
    fun agendaSemHorarios() = captureRoboImage("build/outputs/roborazzi/05b-agenda-sem-horarios.png") { AgendaPacienteSemHorariosPreview() }

    @Test
    fun agendaNomeLongo() = captureRoboImage("build/outputs/roborazzi/05c-agenda-nome-longo.png") { AgendaPacienteNomeLongoPreview() }

    @Test
    @Config(fontScale = 1.3f)
    fun agendaFonte13() = captureRoboImage("build/outputs/roborazzi/05d-agenda-fonte1.3.png") { AgendaPacienteFonte13Preview() }

    @Test
    @Config(fontScale = 1.3f)
    fun faixaDeDiasMarcas() = captureRoboImage("build/outputs/roborazzi/05e-faixa-marcas.png") { FaixaDeDiasMarcasPreview() }
}
