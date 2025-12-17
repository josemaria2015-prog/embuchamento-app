package com.example.mecusinagem

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.mecusinagem.databinding.ActivityCordaCircunferenciaBinding
import kotlin.math.sin

class CordaCircunferenciaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCordaCircunferenciaBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCordaCircunferenciaBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupEdgeToEdge()
        setupClickListeners()
    }

    private fun setupEdgeToEdge() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun setupClickListeners() {
        binding.buttonCalcularCorda.setOnClickListener {
            handleCalcularButton()
        }
    }

    private fun handleCalcularButton() {
        if (binding.buttonCalcularCorda.text == "CALCULAR") {
            calcularCorda()
        } else {
            limparCampos()
        }
    }

    private fun calcularCorda() {
        val diametroText = binding.editTextdiametroCorda.text.toString()
        val furosText = binding.editTextNumeroFuros.text.toString()

        if (diametroText.isEmpty() || furosText.isEmpty()) {
            Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show()
            return
        }

        val diametro = diametroText.toDoubleOrNull()
        val numeroFuros = furosText.toIntOrNull()

        if (diametro == null || numeroFuros == null || numeroFuros < 2) {
            Toast.makeText(this, "Valores invalidos", Toast.LENGTH_SHORT).show()
            return
        }

        // Cálculo da corda
        val angulo = 360.0 / numeroFuros
        val anguloRadianos = Math.toRadians(angulo / 2)
        val corda = diametro * sin(anguloRadianos)

        // Resultado formatado
        val resultado = """
DADOS TECNICOS
Diametro: %.2f mm
Numero de Furos: %d
Angulo entre furos: %.2f°

RESULTADO
Corda: %.2f mm

FORMULA
corda = diametro × sin(angulo ÷ 2)
        """.trimIndent().format(diametro, numeroFuros, angulo, corda)

        binding.textViewResultadoCorda.text = resultado
        binding.buttonCalcularCorda.text = "LIMPAR"
    }

    private fun limparCampos() {
        binding.editTextdiametroCorda.text.clear()
        binding.editTextNumeroFuros.text.clear()
        binding.textViewResultadoCorda.text = ""
        binding.buttonCalcularCorda.text = "CALCULAR"
    }
}

