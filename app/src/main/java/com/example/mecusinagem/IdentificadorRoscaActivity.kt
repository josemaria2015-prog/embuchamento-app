package com.example.mecusinagem

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.mecusinagem.R
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.textfield.TextInputEditText
import kotlin.math.abs

class IdentificadorRoscaActivity : AppCompatActivity() {

    private lateinit var spinnerDiametro: Spinner
    private lateinit var spinnerPassoFios: Spinner
    private lateinit var radioGroupTipo: RadioGroup
    private lateinit var radioGroupSistema: RadioGroup
    private lateinit var textLabelPassoFios: TextView
    private lateinit var buttonIdentificar: MaterialButton
    private lateinit var buttonLimpar: MaterialButton
    private lateinit var buttonBack: ImageButton
    private lateinit var cardResultado: MaterialCardView
    private lateinit var textResultTipo: TextView
    private lateinit var textResultDesignacao: TextView
    private lateinit var textResultAngulo: TextView
    private lateinit var textResultCompatibilidade: TextView
    private lateinit var textResultAplicacao: TextView
    private lateinit var textResultObservacoes: TextView

    // Tabelas de roscas
    private val diametrosMetricos = listOf("6", "8", "10", "12", "14", "16", "18", "20", "22", "24", "27", "30")
    private val diametrosPolegada = listOf("1/4", "5/16", "3/8", "7/16", "1/2", "9/16", "5/8", "3/4", "7/8", "1")

    private val passosMetricos = mapOf(
        "6" to listOf("1.0", "0.75"),
        "8" to listOf("1.25", "1.0"),
        "10" to listOf("1.5", "1.25", "1.0"),
        "12" to listOf("1.75", "1.5", "1.25"),
        "14" to listOf("2.0", "1.5"),
        "16" to listOf("2.0", "1.5"),
        "18" to listOf("2.5", "2.0", "1.5"),
        "20" to listOf("2.5", "2.0", "1.5"),
        "22" to listOf("2.5", "2.0", "1.5"),
        "24" to listOf("3.0", "2.0"),
        "27" to listOf("3.0", "2.0"),
        "30" to listOf("3.5", "2.0")
    )

    private val fiosPolegada = mapOf(
        "1/4" to listOf("20 (UNC)", "28 (UNF)", "26 (BSF)"),
        "5/16" to listOf("18 (UNC)", "24 (UNF)"),
        "3/8" to listOf("16 (UNC/BSW)", "24 (UNF)", "20 (BSF)"),
        "7/16" to listOf("14 (UNC)", "20 (UNF)"),
        "1/2" to listOf("13 (UNC)", "20 (UNF)", "12 (BSW)", "16 (BSF)"),
        "9/16" to listOf("12 (UNC)", "18 (UNF)"),
        "5/8" to listOf("11 (UNC/BSW)", "18 (UNF)", "14 (BSF)"),
        "3/4" to listOf("10 (UNC/BSW)", "16 (UNF)", "12 (BSF)"),
        "7/8" to listOf("9 (UNC)", "14 (UNF)"),
        "1" to listOf("8 (UNC)", "12 (UNF)")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.identificador_rosca)

        initViews()
        setupListeners()
        setupInitialSpinners()
    }

    private fun initViews() {
        spinnerDiametro = findViewById(R.id.spinnerDiametro)
        spinnerPassoFios = findViewById(R.id.spinnerPassoFios)
        radioGroupTipo = findViewById(R.id.radioGroupTipo)
        radioGroupSistema = findViewById(R.id.radioGroupSistema)
        textLabelPassoFios = findViewById(R.id.textLabelPassoFios)
        buttonIdentificar = findViewById(R.id.buttonIdentificar)
        buttonLimpar = findViewById(R.id.buttonLimpar)
        buttonBack = findViewById(R.id.buttonBack)
        cardResultado = findViewById(R.id.cardResultado)
        textResultTipo = findViewById(R.id.textResultTipo)
        textResultDesignacao = findViewById(R.id.textResultDesignacao)
        textResultAngulo = findViewById(R.id.textResultAngulo)
        textResultCompatibilidade = findViewById(R.id.textResultCompatibilidade)
        textResultAplicacao = findViewById(R.id.textResultAplicacao)
        textResultObservacoes = findViewById(R.id.textResultObservacoes)
    }

    private fun setupListeners() {
        buttonBack.setOnClickListener { finish() }

        radioGroupSistema.setOnCheckedChangeListener { _, checkedId ->
            when (checkedId) {
                R.id.radioMilimetro -> {
                    textLabelPassoFios.text = "Passo (mm)"
                    atualizarDiametros(true)
                }
                R.id.radioPolegada -> {
                    textLabelPassoFios.text = "Número de Fios"
                    atualizarDiametros(false)
                }
            }
        }

        spinnerDiametro.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                atualizarPassosFios()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        buttonIdentificar.setOnClickListener {
            identificarRosca()
        }

        buttonLimpar.setOnClickListener {
            limparCampos()
        }
    }

    private fun setupInitialSpinners() {
        atualizarDiametros(true) // Começa com milímetros
    }

    private fun atualizarDiametros(isMetrico: Boolean) {
        val diametros = if (isMetrico) diametrosMetricos else diametrosPolegada

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, diametros)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerDiametro.adapter = adapter

        atualizarPassosFios()
    }

    private fun atualizarPassosFios() {
        val diametroSelecionado = spinnerDiametro.selectedItem?.toString() ?: return
        val isMetrico = findViewById<RadioButton>(R.id.radioMilimetro).isChecked

        val opcoes = if (isMetrico) {
            passosMetricos[diametroSelecionado] ?: listOf("Selecione o diâmetro")
        } else {
            fiosPolegada[diametroSelecionado] ?: listOf("Selecione o diâmetro")
        }

        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, opcoes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerPassoFios.adapter = adapter
    }

    private fun limparCampos() {
        spinnerDiametro.setSelection(0)
        spinnerPassoFios.setSelection(0)
        cardResultado.visibility = View.GONE
    }

    private fun identificarRosca() {
        val diametroStr = spinnerDiametro.selectedItem?.toString() ?: ""
        val passoFiosStr = spinnerPassoFios.selectedItem?.toString() ?: ""

        if (diametroStr.isEmpty() || passoFiosStr.isEmpty()) {
            Toast.makeText(this, "Selecione diâmetro e passo/fios", Toast.LENGTH_SHORT).show()
            return
        }

        val isExterna = findViewById<RadioButton>(R.id.radioExterna).isChecked
        val isMilimetro = findViewById<RadioButton>(R.id.radioMilimetro).isChecked

        val resultado = if (isMilimetro) {
            identificarRoscaMetrica(diametroStr, passoFiosStr, isExterna)
        } else {
            identificarRoscaPolegada(diametroStr, passoFiosStr, isExterna)
        }

        mostrarResultado(resultado)
    }

    private fun identificarRoscaMetrica(diametro: String, passo: String, isExterna: Boolean): RoscaInfo {
        val diam = diametro.toDoubleOrNull() ?: 0.0
        val p = passo.toDoubleOrNull() ?: 0.0

        val designacao = "M${diam.toInt()}x$passo"
        val tipo = if (isExterna) "F" else "I"

        return RoscaInfo(
            tipo = "MÉTRICA",
            designacao = "$designacao $tipo",
            angulo = "60°",
            compatibilidades = listOf(
                "✔ Padrão ISO internacional",
                "✔ Usada mundialmente"
            ),
            aplicacao = "Parafusos, porcas e fixações em geral",
            observacoes = when {
                p == 1.5 && diam >= 8 && diam <= 12 -> "Passo grosso padrão"
                p == 1.25 && diam >= 8 && diam <= 12 -> "Passo fino"
                p == 0.75 && diam >= 4 && diam <= 6 -> "Passo fino para precisão"
                else -> "Rosca métrica ISO ${if (p > 1.5) "grossa" else "fina"}"
            }
        )
    }

    private fun identificarRoscaPolegada(diametro: String, fiosCompleto: String, isExterna: Boolean): RoscaInfo {
        // Extrair apenas o número de fios (antes do parênteses)
        val numFios = fiosCompleto.split(" ")[0].toIntOrNull() ?: 0
        val tipoRosca = if (fiosCompleto.contains("(")) {
            fiosCompleto.substringAfter("(").substringBefore(")")
        } else ""

        val tipo = if (isExterna) "F" else "I"

        return when (tipoRosca) {
            "UNC" -> RoscaInfo(
                tipo = "UNC",
                designacao = "$diametro\" – $numFios $tipo",
                angulo = "60°",
                compatibilidades = listOf(
                    "❌ Não compatível com Whitworth (55°)",
                    "❌ Não compatível com BSP",
                    "✔ Compatível com UNF (mesmo ângulo)"
                ),
                aplicacao = "Estrutura, manutenção, carga",
                observacoes = "Rosca grossa - maior resistência e montagem rápida"
            )
            "UNF" -> RoscaInfo(
                tipo = "UNF",
                designacao = "$diametro\" – $numFios $tipo",
                angulo = "60°",
                compatibilidades = listOf(
                    "❌ Não compatível com Whitworth (55°)",
                    "✔ Compatível com UNC (mesmo ângulo)"
                ),
                aplicacao = "Precisão, automotivo",
                observacoes = "Rosca fina - maior precisão e resistência a vibração"
            )
            "BSW" -> RoscaInfo(
                tipo = "BSW",
                designacao = "$diametro\" – $numFios $tipo",
                angulo = "55°",
                compatibilidades = listOf(
                    "❌ Não compatível com UNC/UNF (60°)",
                    "⚠ Cuidado: confusão comum com UNC"
                ),
                aplicacao = "Máquinas inglesas antigas",
                observacoes = "Ângulo característico de 55° - padrão britânico antigo"
            )
            "BSF" -> RoscaInfo(
                tipo = "BSF",
                designacao = "$diametro\" – $numFios $tipo",
                angulo = "55°",
                compatibilidades = listOf(
                    "❌ Não compatível com UNC/UNF (60°)",
                    "✔ Mesmo ângulo do BSW"
                ),
                aplicacao = "Mecânica fina britânica",
                observacoes = "Rosca fina britânica - para aplicações de precisão"
            )
            else -> RoscaInfo(
                tipo = "INDEFINIDO",
                designacao = "$diametro\" – $numFios $tipo",
                angulo = "Verificar especificação",
                compatibilidades = listOf("⚠ Selecione uma opção válida"),
                aplicacao = "Verificar tabelas específicas",
                observacoes = ""
            )
        }
    }

    private fun mostrarResultado(info: RoscaInfo) {
        textResultTipo.text = info.tipo
        textResultDesignacao.text = info.designacao
        textResultAngulo.text = info.angulo

        val compatibilidadesText = info.compatibilidades.joinToString("\n")
        textResultCompatibilidade.text = compatibilidadesText

        textResultAplicacao.text = "✔ ${info.aplicacao}"

        if (info.observacoes.isNotEmpty()) {
            textResultObservacoes.text = info.observacoes
            textResultObservacoes.visibility = View.VISIBLE
        } else {
            textResultObservacoes.visibility = View.GONE
        }

        cardResultado.visibility = View.VISIBLE
    }

    data class RoscaInfo(
        val tipo: String,
        val designacao: String,
        val angulo: String,
        val compatibilidades: List<String>,
        val aplicacao: String,
        val observacoes: String
    )
}