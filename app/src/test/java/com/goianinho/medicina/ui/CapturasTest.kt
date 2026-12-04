package com.goianinho.medicina.ui

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.goianinho.medicina.ui.comum.visual.PreviewComponentes
import com.goianinho.medicina.ui.home.BarraInferiorPreview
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
}
