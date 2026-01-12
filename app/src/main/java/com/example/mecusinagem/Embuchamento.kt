package com.example.mecusinagem

import android.content.res.ColorStateList
import android.graphics.Color
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.Environment
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.mecusinagem.databinding.ActivityEmbuchamentoBinding
import java.io.File
import java.io.FileOutputStream

class Embuchamento : AppCompatActivity() {

    private lateinit var binding: ActivityEmbuchamentoBinding
    private var isShowingResult = false

    private val PREFS_NAME = "embuchamento_history"
    private val MAX_HISTORY = 20
    private val sharedPreferences by lazy { getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEmbuchamentoBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupSpinners()
        setupInputListeners()
        setupClickListeners()

        binding.buttonCopiar.setOnClickListener {
            val clipboard = getSystemService(CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Embuchamento", binding.textViewResultadoInterferencia.text)
            clipboard.setPrimaryClip(clip)
            Toast.makeText(this, "Resultado copiado!", Toast.LENGTH_LONG).show()
        }

        binding.buttonPdf.setOnClickListener { salvarComoPdf() }
        binding.buttonWhats.setOnClickListener { compartilharNoWhats() }
        binding.buttonHistorico.setOnClickListener { mostrarHistorico() }
        binding.buttonHistorico.visibility = View.VISIBLE

        binding.buttonCopiar.visibility = View.GONE
        binding.buttonPdf.visibility = View.GONE
        binding.buttonWhats.visibility = View.GONE

        updateButtonState()
    }

    private fun setupSpinners() {
        val materiais = arrayOf(
            "Selecione",
            "Aço Carbono (E=210 GPa)",
            "Aço Inox (E=200 GPa)",
            "Alumínio (E=70 GPa)",
            "Bronze (E=105 GPa)",
            "Latão (E=100 GPa)",
            "Ferro Fundido (E=100 GPa)"
        )
        val adapterMat = ArrayAdapter(this, android.R.layout.simple_spinner_item, materiais)
        adapterMat.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerMaterialEixo.adapter = adapterMat
        binding.spinnerMaterialBucha.adapter = adapterMat

        val tiposAjuste = arrayOf(
            "Selecione",
            "Interferência Leve (H7/k6)",
            "Interferência Média (H7/n6)",
            "Interferência Forte (H7/p6)",
            "Interferência Muito Forte (H7/s6)",
            "Ajuste Deslizante (H7/h6)",
            "Folga Leve (H7/g6)"
        )
        val adapterTipo = ArrayAdapter(this, android.R.layout.simple_spinner_item, tiposAjuste)
        adapterTipo.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        binding.spinnerTipoAjuste.adapter = adapterTipo

        val reset = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p0: AdapterView<*>?, p1: View?, p2: Int, p3: Long) = revertToInitialState()
            override fun onNothingSelected(p0: AdapterView<*>?) {}
        }
        binding.spinnerMaterialEixo.onItemSelectedListener = reset
        binding.spinnerMaterialBucha.onItemSelectedListener = reset
        binding.spinnerTipoAjuste.onItemSelectedListener = reset
    }

    private fun setupInputListeners() {
        val watcher = object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = revertToInitialState()
            override fun afterTextChanged(s: Editable?) {}
        }
        binding.editTextDiametroNominal.addTextChangedListener(watcher)
        binding.editTextDiametroEixoReal.addTextChangedListener(watcher)
        binding.editTextComprimento.addTextChangedListener(watcher)
    }

    private fun setupClickListeners() {
        binding.buttonCalcularInterferencia.setOnClickListener {
            if (isShowingResult) limparCampos() else calcular()
        }
    }

    private fun limparCampos() {
        binding.editTextDiametroNominal.text?.clear()
        binding.editTextDiametroEixoReal.text?.clear()
        binding.editTextComprimento.text?.clear()
        binding.spinnerMaterialEixo.setSelection(0)
        binding.spinnerMaterialBucha.setSelection(0)
        binding.spinnerTipoAjuste.setSelection(0)
        revertToInitialState()

        binding.buttonCopiar.visibility = View.GONE
        binding.buttonPdf.visibility = View.GONE
        binding.buttonWhats.visibility = View.GONE
    }

    private fun updateButtonState() {
        if (isShowingResult) {
            binding.buttonCalcularInterferencia.text = "LIMPAR"
            binding.buttonCalcularInterferencia.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#D32F2F"))
            binding.buttonCalcularInterferencia.setTextColor(Color.WHITE)
        } else {
            binding.buttonCalcularInterferencia.text = "CALCULAR"
            binding.buttonCalcularInterferencia.backgroundTintList = ColorStateList.valueOf(Color.parseColor("#4CAF50"))
            binding.buttonCalcularInterferencia.setTextColor(Color.BLACK)
        }
    }

    private fun revertToInitialState() {
        if (isShowingResult) {
            isShowingResult = false
            updateButtonState()
        }
        binding.textViewResultadoInterferencia.visibility = View.GONE
    }

    private fun calcular() {
        val dNomStr = binding.editTextDiametroNominal.text.toString().replace(",", ".")
        val dRealStr = binding.editTextDiametroEixoReal.text.toString().replace(",", ".")
        val lStr = binding.editTextComprimento.text.toString().replace(",", ".")

        val diametroNominal = dNomStr.toDoubleOrNull()
        val diametroEixoReal = dRealStr.toDoubleOrNull()
        val comprimento = lStr.toDoubleOrNull()

        val matEixo = binding.spinnerMaterialEixo.selectedItem.toString()
        val matBucha = binding.spinnerMaterialBucha.selectedItem.toString()
        val tipo = binding.spinnerTipoAjuste.selectedItem.toString()

        // ========== VALIDAÇÕES ==========
        if (diametroNominal == null || diametroNominal <= 0) {
            Toast.makeText(this, "⚠️ Informe o diâmetro nominal!", Toast.LENGTH_LONG).show()
            return
        }

        if (comprimento == null || comprimento <= 0) {
            Toast.makeText(this, "⚠️ Informe o comprimento!", Toast.LENGTH_LONG).show()
            return
        }

        if (matEixo == "Selecione" || matBucha == "Selecione" || tipo == "Selecione") {
            Toast.makeText(this, "⚠️ Preencha todos os campos!", Toast.LENGTH_LONG).show()
            return
        }

        // ========== VALIDAÇÃO DO DIÂMETRO REAL ==========
        // Se o usuário informou diâmetro real, valida se é razoável
        if (diametroEixoReal != null && diametroEixoReal > 0) {
            val diff = kotlin.math.abs(diametroEixoReal - diametroNominal)

            if (diff > 0.5) {
                Toast.makeText(
                    this,
                    "⚠️ Diâmetro real muito diferente do nominal!\nDiferença: ${"%.3f".format(diff)}mm",
                    Toast.LENGTH_LONG
                ).show()
                return
            }

            if (diametroEixoReal > diametroNominal + 0.1) {
                Toast.makeText(
                    this,
                    "⚠️ Eixo maior que o nominal!\nVerifique a medição.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        // ========== LÓGICA CORRIGIDA ==========
        // Passa NULL se o campo estiver vazio, ou o valor medido se foi informado
        val dEixoParaCalculo = if (diametroEixoReal != null && diametroEixoReal > 0) {
            diametroEixoReal  // Usuário mediu o eixo
        } else {
            null  // Calcula pela norma ISO
        }

        // Exibe mensagem informativa
        if (dEixoParaCalculo == null) {
            Toast.makeText(
                this,
                "📐 Calculando dimensões teóricas ISO\n(campo 'diâmetro real' vazio)",
                Toast.LENGTH_SHORT
            ).show()
        } else {
            Toast.makeText(
                this,
                "✓ Usando diâmetro medido: ${"%.3f".format(dEixoParaCalculo)}mm",
                Toast.LENGTH_SHORT
            ).show()
        }

        val resultado = EmbuchamentoCalculator.calcularComEixoExato(
            dNominal = diametroNominal,
            dEixoReal = dEixoParaCalculo,  // ← Pode ser null!
            L = comprimento,
            matEixo = matEixo,
            matBucha = matBucha,
            tipoAjuste = tipo
        )
        // ====================================

        binding.textViewResultadoInterferencia.text = resultado
        binding.textViewResultadoInterferencia.visibility = View.VISIBLE
        isShowingResult = true

        salvarNoHistorico(resultado)

        binding.buttonCopiar.visibility = View.VISIBLE
        binding.buttonPdf.visibility = View.VISIBLE
        binding.buttonWhats.visibility = View.VISIBLE

        updateButtonState()
    }

    private fun salvarComoPdf() {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas
        val paint = Paint()

        val texto = binding.textViewResultadoInterferencia.text.toString()
        val linhas = texto.split("\n")
        var y = 60f

        paint.textSize = 32f
        paint.isFakeBoldText = true
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("OFICINA DO JOSÉ", 595f / 2, y, paint)
        y += 40
        canvas.drawText("CÁLCULO DE EMBUCHAMENTO", 595f / 2, y, paint)
        y += 60

        paint.strokeWidth = 3f
        canvas.drawLine(50f, y, 545f, y, paint)
        y += 40

        paint.textAlign = Paint.Align.LEFT
        paint.textSize = 20f
        paint.isFakeBoldText = false
        for (linha in linhas) {
            canvas.drawText(linha, 60f, y, paint)
            y += 35
        }

        y += 50
        paint.textSize = 16f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("Calculado pelo App MecUsinagem - 2025", 595f / 2, y, paint)

        pdfDocument.finishPage(page)

        val file = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "Embuchamento_${System.currentTimeMillis()}.pdf"
        )

        try {
            pdfDocument.writeTo(FileOutputStream(file))
            Toast.makeText(this, "PDF salvo em Downloads!", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao salvar PDF", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        } finally {
            pdfDocument.close()
        }
    }

    private fun compartilharNoWhats() {
        val mensagem = """
            "*OFICINA DO JOSÉ - CÁLCULO DE EMBUCHAMENTO*"
            
            ${binding.textViewResultadoInterferencia.text}
            
            Calculado com precisão pelo app do mestre!
        """.trimIndent()

        val intent = Intent(Intent.ACTION_SEND)
        intent.type = "text/plain"
        intent.putExtra(Intent.EXTRA_TEXT, mensagem)
        intent.setPackage("com.whatsapp")

        try {
            startActivity(intent)
        } catch (e: Exception) {
            val geral = Intent(Intent.ACTION_SEND)
            geral.type = "text/plain"
            geral.putExtra(Intent.EXTRA_TEXT, mensagem)
            startActivity(Intent.createChooser(geral, "Compartilhar cálculo"))
        }
    }

    private fun salvarNoHistorico(resultado: String) {
        val listaAtual = sharedPreferences.getStringSet("lista", mutableSetOf())?.toMutableSet() ?: mutableSetOf()

        listaAtual.add(resultado)
        if (listaAtual.size > MAX_HISTORY) {
            val iterator = listaAtual.iterator()
            iterator.next()
            iterator.remove()
        }

        sharedPreferences.edit().putStringSet("lista", listaAtual).apply()
    }

    private fun mostrarHistorico() {
        val lista = sharedPreferences.getStringSet("lista", setOf())?.reversed() ?: emptySet()
        if (lista.isEmpty()) {
            Toast.makeText(this, "Histórico vazio", Toast.LENGTH_SHORT).show()
            return
        }

        val historicoTexto = lista.joinToString("\n\n" + "═".repeat(50) + "\n\n")

        androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("ÚLTIMOS 20 CÁLCULOS")
            .setMessage(historicoTexto)
            .setPositiveButton("FECHAR") { _, _ -> }
            .setNeutralButton("LIMPAR HISTÓRICO") { _, _ ->
                sharedPreferences.edit().clear().apply()
                Toast.makeText(this, "Histórico limpo!", Toast.LENGTH_SHORT).show()
            }
            .show()
    }
}