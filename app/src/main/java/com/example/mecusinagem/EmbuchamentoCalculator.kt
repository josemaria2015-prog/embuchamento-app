package com.example.mecusinagem

import kotlin.math.*

object EmbuchamentoCalculator {

    private data class Material(val E: Double, val nu: Double, val alpha: Double)

    private val materiais = mapOf(
        "Aço Carbono (E=210 GPa)" to Material(210.0, 0.30, 12e-6),
        "Aço Inox (E=200 GPa)"     to Material(200.0, 0.30, 17e-6),
        "Alumínio (E=70 GPa)"      to Material(70.0, 0.33, 23e-6),
        "Bronze (E=105 GPa)"       to Material(105.0, 0.34, 18e-6),
        "Latão (E=100 GPa)"        to Material(100.0, 0.34, 20e-6),
        "Ferro Fundido (E=100 GPa)" to Material(100.0, 0.26, 11e-6)
    )

    private data class Tolerancia(
        val eixoSup: Double,
        val eixoInf: Double,
        val furoSup: Double,
        val furoInf: Double = 0.0
    )

    private fun getToleranciaISO(d: Double, tipo: String): Tolerancia {
        val IT7 = when {
            d <= 3   -> 0.010
            d <= 6   -> 0.012
            d <= 10  -> 0.015
            d <= 18  -> 0.018
            d <= 30  -> 0.021
            d <= 50  -> 0.025
            d <= 80  -> 0.030
            d <= 120 -> 0.035
            else     -> 0.040
        }

        val IT6 = (IT7 * 0.6).roundTo(3)
        val furoH7 = IT7

        return when {
            tipo.contains("Leve") || tipo.contains("k6") -> {
                val k6_sup = when {
                    d <= 3   -> 0.006
                    d <= 6   -> 0.010
                    d <= 10  -> 0.010
                    d <= 18  -> 0.012
                    d <= 30  -> 0.015
                    d <= 50  -> 0.018
                    d <= 80  -> 0.021
                    else     -> 0.025
                }
                val k6_inf = (k6_sup - IT6).roundTo(3)
                Tolerancia(k6_sup, k6_inf, furoH7, 0.0)
            }

            tipo.contains("Média") || tipo.contains("n6") -> {
                val n6_sup = when {
                    d <= 3   -> 0.014
                    d <= 6   -> 0.020
                    d <= 10  -> 0.025
                    d <= 18  -> 0.028
                    d <= 30  -> 0.033
                    d <= 50  -> 0.043
                    d <= 80  -> 0.054
                    else     -> 0.066
                }
                val n6_inf = (n6_sup - IT6).roundTo(3)
                Tolerancia(n6_sup, n6_inf, furoH7, 0.0)
            }

            tipo.contains("Forte") || tipo.contains("p6") -> {
                val p6_sup = when {
                    d <= 3   -> 0.020
                    d <= 6   -> 0.028
                    d <= 10  -> 0.034
                    d <= 18  -> 0.040
                    d <= 30  -> 0.048
                    d <= 50  -> 0.059
                    d <= 80  -> 0.073
                    else     -> 0.090
                }
                val p6_inf = (p6_sup - IT6).roundTo(3)
                Tolerancia(p6_sup, p6_inf, furoH7, 0.0)
            }

            tipo.contains("Muito Forte") || tipo.contains("s6") -> {
                val s6_sup = when {
                    d <= 3   -> 0.027
                    d <= 6   -> 0.041
                    d <= 10  -> 0.051
                    d <= 18  -> 0.059
                    d <= 30  -> 0.072
                    d <= 50  -> 0.093
                    d <= 80  -> 0.117
                    else     -> 0.146
                }
                val s6_inf = (s6_sup - IT6).roundTo(3)
                Tolerancia(s6_sup, s6_inf, furoH7, 0.0)
            }

            tipo.contains("Deslizante") || tipo.contains("h6") -> {
                Tolerancia(0.0, -IT6, furoH7, 0.0)
            }

            tipo.contains("Folga") || tipo.contains("g6") -> {
                val g6_sup = when {
                    d <= 3   -> -0.002
                    d <= 6   -> -0.004
                    d <= 10  -> -0.005
                    d <= 18  -> -0.006
                    d <= 30  -> -0.007
                    d <= 50  -> -0.009
                    d <= 80  -> -0.010
                    else     -> -0.012
                }
                val g6_inf = (g6_sup - IT6).roundTo(3)
                Tolerancia(g6_sup, g6_inf, furoH7, 0.0)
            }

            else -> {
                val n6_sup = if (d <= 50) 0.043 else 0.054
                val n6_inf = (n6_sup - IT6).roundTo(3)
                Tolerancia(n6_sup, n6_inf, furoH7, 0.0)
            }
        }
    }

    private fun Double.roundTo(decimals: Int): Double {
        var multiplier = 1.0
        repeat(decimals) { multiplier *= 10 }
        return round(this * multiplier) / multiplier
    }

    // ========== FUNÇÃO CORRIGIDA ==========
    fun calcularComEixoExato(
        dNominal: Double,
        dEixoReal: Double?,  // Pode ser null!
        L: Double,
        matEixo: String,
        matBucha: String,
        tipoAjuste: String
    ): String {

        val eixoMat  = materiais[matEixo]!!
        val buchaMat = materiais[matBucha]!!
        val tol = getToleranciaISO(dNominal, tipoAjuste)

        // Furo segue a norma H7
        val furoMax = (dNominal + tol.furoSup).roundTo(3)
        val furoMin = (dNominal + tol.furoInf).roundTo(3)
        val furoMedio = ((furoMax + furoMin) / 2).roundTo(3)

        // Calcula dimensões do EIXO conforme norma ISO
        val eixoMaxISO = (dNominal + tol.eixoSup).roundTo(3)
        val eixoMinISO = (dNominal + tol.eixoInf).roundTo(3)
        val eixoMedioISO = ((eixoMaxISO + eixoMinISO) / 2).roundTo(3)

        // ========== LÓGICA CORRIGIDA ==========
        // Se o usuário MEDIU o eixo, usa a medição
        // Se NÃO mediu, usa o eixo MÉDIO calculado pela norma ISO
        val eixoUsado = dEixoReal ?: eixoMedioISO
        val usouMedicao = dEixoReal != null
        // ======================================

        // Interferências/Folgas com o eixo escolhido
        val interfComFuroMin = (eixoUsado - furoMin).roundTo(3)
        val interfComFuroMax = (eixoUsado - furoMax).roundTo(3)
        val interfComFuroMedio = (eixoUsado - furoMedio).roundTo(3)

        // Usa interferência com furo médio para cálculos
        val interfCalc = interfComFuroMedio

        // Determina se é interferência ou folga
        val tipoAjusteReal = when {
            interfComFuroMin > 0 && interfComFuroMax > 0 -> "INTERFERÊNCIA"
            interfComFuroMin < 0 && interfComFuroMax < 0 -> "FOLGA LIVRE"
            interfComFuroMin <= 0 && interfComFuroMax > -0.005 -> "AJUSTE JUSTO"
            else -> "TRANSIÇÃO"
        }

        val De = dNominal * 1.8

        // Pressão de contato
        val p = if (interfCalc > 0) {
            val di = dNominal
            val de = De
            val Cb = (de.pow(2) + di.pow(2)) / (de.pow(2) - di.pow(2)) + buchaMat.nu
            val Ce = buchaMat.nu

            val deltaEfetivo = interfCalc / di
            (deltaEfetivo * 1000) / (Cb/buchaMat.E + Ce/eixoMat.E)
        } else 0.0

        val mu = 0.12
        val area = PI * dNominal * L
        val Fmont = if (interfCalc > 0) p * area * mu / 1000 else 0.0

        val torque = if (interfCalc > 0) {
            val raio = dNominal / 2.0 / 1000
            p * area * mu * raio
        } else 0.0

        val tensaoTangencial = if (interfCalc > 0) {
            p * (De.pow(2) + dNominal.pow(2)) / (De.pow(2) - dNominal.pow(2))
        } else 0.0

        val limiteFerrFund = 200.0
        val alertaFerrFund = buchaMat.E == 100.0 && tensaoTangencial > limiteFerrFund * 0.5

        // Método baseado na interferência real
        val metodo = when {
            interfCalc < -0.010 -> "Montagem manual (folga livre)"
            interfCalc < 0.000  -> "Manual com folga controlada"
            interfCalc <= 0.005 -> "Manual ou macete leve"
            interfCalc <= 0.015 -> "Macete ou prensa manual (≈${(Fmont*1.2).toInt()} kN)"
            interfCalc <= 0.030 -> "Prensa hidráulica (≈${(Fmont*1.2).toInt()} kN)"
            interfCalc <= 0.045 -> "Prensa hidráulica + aquecimento OU térmica"
            interfCalc <= 0.080 -> "MONTAGEM TÉRMICA obrigatória"
            else -> "INTERFERÊNCIA EXCESSIVA - Revisar projeto!"
        }

        val tempAquec = if (interfCalc > 0.030) {
            val deltaT = (interfCalc / (dNominal * buchaMat.alpha)) + 50
            deltaT.toInt()
        } else 0

        val avisoFerrFund = if (alertaFerrFund) {
            "\n⚠️  ATENÇÃO: Tensão alta para ferro fundido!\n   Risco de trinca na bucha.\n   Considere ajuste mais leve ou aqueça a bucha.\n"
        } else ""

        // Determina valor e tipo de ajuste para exibição
        val valorAjuste = kotlin.math.abs(interfCalc)
        val descricaoAjuste = when (tipoAjusteReal) {
            "INTERFERÊNCIA" -> "Interferência: ${"%.3f".format(valorAjuste)} mm"
            "FOLGA LIVRE" -> "Folga: ${"%.3f".format(valorAjuste)} mm"
            else -> "Ajuste de transição (próximo de zero)"
        }

        // ========== SAÍDA FORMATADA ==========
        return if (usouMedicao) {
            // MODO: Peça já usinada (verificação)
            """
╔══════════════════════════════════════════╗
     RESULTADO PARA A OFICINA (MEDIDO)
╚══════════════════════════════════════════╝

   DIMENSÕES REAIS MEDIDAS
   
   Eixo medido: ${"%.3f".format(eixoUsado)} mm ✓
   Furo H7 (norma): ${"%.3f".format(furoMin)} a ${"%.3f".format(furoMax)} mm
   Furo médio esperado: ${"%.3f".format(furoMedio)} mm
   
   $descricaoAjuste
   Tipo: $tipoAjusteReal
$avisoFerrFund
╔══════════════════════════════════════════╗
        DADOS TÉCNICOS (CALCULADOS)
╚══════════════════════════════════════════╝

Eixo Ø ${"%.3f".format(eixoUsado)} mm × ${L.toInt()} mm
Eixo: ${matEixo.substringBefore(" (")}
Bucha: ${matBucha.substringBefore(" (")}
Ajuste especificado: $tipoAjuste

${if (interfCalc > 0) """
Pressão de contato: ${"%.1f".format(p)} MPa
Tensão na bucha: ${"%.1f".format(tensaoTangencial)} MPa
Força de montagem: ${"%.1f".format(Fmont)} kN
Torque transmissível: ${torque.roundToInt()} N·m
""" else if (tipoAjusteReal == "FOLGA LIVRE") """
Folga média: ${"%.3f".format(kotlin.math.abs(interfCalc))} mm
Montagem livre - sem pressão
Eixo desliza livremente no furo
""" else """
Ajuste justo - montagem precisa
Sem pressão significativa
Pode ter leve interferência ou folga
"""}

Método recomendado → $metodo

${if (tempAquec > 100) """
╔══════════════════════════════════════════╗
       MONTAGEM TÉRMICA NECESSÁRIA
╚══════════════════════════════════════════╝
• Aquecer BUCHA até ${tempAquec}°C
  (ou resfriar eixo com nitrogênio líquido)
• Usar pirômetro para controlar temperatura
• Montar RAPIDAMENTE após aquecimento
""" else if (interfCalc > 0.012) """
Preparação para montagem:
• Aplicar óleo fino (reduz força 30%)
• Alinhar perfeitamente antes de prensar
• Prensar com velocidade constante
• Verificar perpendicularidade
""" else if (interfCalc > 0) """
Preparação para montagem:
• Limpeza total das superfícies
• Pode usar macete de bronze/nylon
• Aplicar óleo fino se necessário
• Verificar alinhamento
""" else ""}

IMPORTANTE - MEÇA O FURO REAL!
• Furo pode variar de ${"%.3f".format(furoMin)} a ${"%.3f".format(furoMax)} mm
• Use micrômetro de 3 pontas (±0,001mm)
• Meça em 3 posições ao longo do furo
• A interferência real depende do furo usinado
            """.trimIndent()
        } else {
            // MODO: Planejamento (teórico ISO)
            """
╔══════════════════════════════════════════╗
    DIMENSÕES TEÓRICAS ISO (PROJETO)
╚══════════════════════════════════════════╝

   ESPECIFICAÇÃO DO PROJETO
   
   Diâmetro nominal: Ø${"%.0f".format(dNominal)} mm
   Ajuste especificado: $tipoAjuste
   
   ┌─────────────────────────────────────┐
   │  DIMENSÕES CALCULADAS PELA NORMA    │
   └─────────────────────────────────────┘
   
   EIXO (deve ser usinado):
   • Máximo: Ø${"%.3f".format(eixoMaxISO)} mm
   • Mínimo: Ø${"%.3f".format(eixoMinISO)} mm
   • Médio:  Ø${"%.3f".format(eixoMedioISO)} mm ← USAR
   
   FURO H7 (norma padrão):
   • Máximo: Ø${"%.3f".format(furoMax)} mm
   • Mínimo: Ø${"%.3f".format(furoMin)} mm
   • Médio:  Ø${"%.3f".format(furoMedio)} mm
   
   ┌─────────────────────────────────────┐
   │  INTERFERÊNCIA/FOLGA ESPERADA       │
   └─────────────────────────────────────┘
   
   Com eixo médio (Ø${"%.3f".format(eixoMedioISO)} mm):
   • $descricaoAjuste
   • Tipo: $tipoAjusteReal
$avisoFerrFund
╔══════════════════════════════════════════╗
        DADOS TÉCNICOS (PREVISÃO)
╚══════════════════════════════════════════╝

Eixo Ø ${"%.3f".format(eixoMedioISO)} mm × ${L.toInt()} mm
Eixo: ${matEixo.substringBefore(" (")}
Bucha: ${matBucha.substringBefore(" (")}

${if (interfCalc > 0) """
Pressão de contato: ${"%.1f".format(p)} MPa
Tensão na bucha: ${"%.1f".format(tensaoTangencial)} MPa
Força de montagem: ${"%.1f".format(Fmont)} kN
Torque transmissível: ${torque.roundToInt()} N·m
""" else if (tipoAjusteReal == "FOLGA LIVRE") """
Folga prevista: ${"%.3f".format(kotlin.math.abs(interfCalc))} mm
Montagem livre - sem pressão
Eixo desliza livremente no furo
""" else """
Ajuste justo - montagem precisa
Sem pressão significativa
Pode ter leve interferência ou folga
"""}

Método recomendado → $metodo

${if (tempAquec > 100) """
╔══════════════════════════════════════════╗
       MONTAGEM TÉRMICA NECESSÁRIA
╚══════════════════════════════════════════╝
• Aquecer BUCHA até ${tempAquec}°C
  (ou resfriar eixo com nitrogênio líquido)
• Usar pirômetro para controlar temperatura
• Montar RAPIDAMENTE após aquecimento
""" else if (interfCalc > 0.012) """
Preparação para montagem:
• Aplicar óleo fino (reduz força 30%)
• Alinhar perfeitamente antes de prensar
• Prensar com velocidade constante
• Verificar perpendicularidade
""" else if (interfCalc > 0) """
Preparação para montagem:
• Limpeza total das superfícies
• Pode usar macete de bronze/nylon
• Aplicar óleo fino se necessário
• Verificar alinhamento
""" else ""}

⚠️  APÓS USINAR O EIXO:
• MEÇA o diâmetro real com micrômetro
• INFORME a medida no campo "Diâmetro Real"
• RECALCULE para verificar a montagem
            """.trimIndent()
        }
    }

    // Função original mantida para compatibilidade
    fun calcular(
        dNominal: Double,
        L: Double,
        matEixo: String,
        matBucha: String,
        tipoAjuste: String
    ): String {
        // Chama a função nova SEM passar diâmetro real (modo projeto)
        return calcularComEixoExato(dNominal, null, L, matEixo, matBucha, tipoAjuste)
    }
}