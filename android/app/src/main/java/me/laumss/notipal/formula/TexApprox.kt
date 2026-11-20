package me.laumss.notipal.formula

   
                                                                     
                                  
   
object TexApprox {
    private val SYMBOLS = mapOf(
        "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ", "epsilon" to "ε", "varepsilon" to "ε", "zeta" to "ζ",
        "eta" to "η", "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ", "lambda" to "λ", "mu" to "μ",
        "nu" to "ν", "xi" to "ξ", "pi" to "π", "rho" to "ρ", "sigma" to "σ", "tau" to "τ", "upsilon" to "υ", "phi" to "φ",
        "varphi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω", "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ",
        "Lambda" to "Λ", "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ", "Psi" to "Ψ", "Omega" to "Ω",
        "times" to "×", "div" to "÷", "cdot" to "·", "pm" to "±", "mp" to "∓", "leq" to "≤", "le" to "≤", "geq" to "≥",
        "ge" to "≥", "neq" to "≠", "ne" to "≠", "approx" to "≈", "equiv" to "≡", "sim" to "∼", "propto" to "∝",
        "infty" to "∞", "partial" to "∂", "nabla" to "∇", "in" to "∈", "notin" to "∉", "subset" to "⊂", "supset" to "⊃",
        "subseteq" to "⊆", "supseteq" to "⊇", "cup" to "∪", "cap" to "∩", "emptyset" to "∅", "varnothing" to "∅",
        "forall" to "∀", "exists" to "∃", "neg" to "¬", "land" to "∧", "lor" to "∨", "to" to "→", "rightarrow" to "→",
        "leftarrow" to "←", "Rightarrow" to "⇒", "Leftarrow" to "⇐", "Leftrightarrow" to "⇔", "leftrightarrow" to "↔",
        "implies" to "⇒", "iff" to "⇔", "mapsto" to "↦", "sum" to "∑", "prod" to "∏", "int" to "∫", "oint" to "∮",
        "angle" to "∠", "perp" to "⊥", "parallel" to "∥", "triangle" to "△", "circ" to "∘", "degree" to "°",
        "prime" to "′", "cdots" to "⋯", "ldots" to "…", "dots" to "…", "therefore" to "∴", "because" to "∵",
        "ell" to "ℓ", "hbar" to "ℏ", "quad" to " ", "qquad" to "  ", "lt" to "<", "gt" to ">", "mid" to "|",
        "langle" to "⟨", "rangle" to "⟩", "lfloor" to "⌊", "rfloor" to "⌋", "lceil" to "⌈", "rceil" to "⌉",
        "ldotp" to ".", "colon" to ":", "star" to "*", "ast" to "*", "bullet" to "•", "oplus" to "⊕", "otimes" to "⊗",
    )
                     
    private val WORDS = setOf(
        "sin", "cos", "tan", "cot", "sec", "csc", "arcsin", "arccos", "arctan", "sinh", "cosh", "tanh", "log", "ln", "lg",
        "lim", "max", "min", "exp", "det", "gcd", "mod", "deg", "dim", "ker", "sup", "inf", "arg",
    )
                            
    private val WRAPPERS = setOf(
        "text", "mathrm", "mathbf", "mathit", "mathsf", "mathtt", "textbf", "textit", "textrm", "operatorname", "boldsymbol",
        "bm", "mathbb", "mathcal", "displaystyle", "textstyle",
    )
                   
    private val IGNORED = setOf("left", "right", "big", "Big", "bigg", "Bigg", "bigl", "bigr", "Bigl", "Bigr", "limits", "nolimits", "displaystyle", "textstyle")
                         
    private val ACCENTS = mapOf(
        "vec" to "⃗", "overrightarrow" to "⃗", "bar" to "̄", "overline" to "̄", "hat" to "̂",
        "widehat" to "̂", "tilde" to "̃", "widetilde" to "̃", "dot" to "̇", "ddot" to "̈",
    )
    private const val SUP_FROM = "0123456789+-=()ni"
    private const val SUP_TO = "⁰¹²³⁴⁵⁶⁷⁸⁹⁺⁻⁼⁽⁾ⁿⁱ"
    private const val SUB_FROM = "0123456789+-=()aeoxhklmnpstijruv"
    private const val SUB_TO = "₀₁₂₃₄₅₆₇₈₉₊₋₌₍₎ₐₑₒₓₕₖₗₘₙₚₛₜᵢⱼᵣᵤᵥ"

    private class Unsupported : Exception()

    fun approx(tex: String): String = try {
        Parser(tex).run().trim().ifEmpty { "$" + tex + "$" }
    } catch (e: Unsupported) {
        "$" + tex + "$"
    }

    private class Parser(private val src: String) {
        private var i = 0

        fun run(): String = sequence(stopAtBrace = false)

        private fun sequence(stopAtBrace: Boolean): String {
            val out = StringBuilder()
            while (i < src.length) {
                val c = src[i]
                when {
                    c == '}' -> { if (stopAtBrace) return out.toString(); throw Unsupported() }
                    c == '{' -> { i++; out.append(sequence(stopAtBrace = true)); expect('}') }
                    c == '^' || c == '_' -> { i++; out.append(script(c == '^', argument())) }
                    c == '\\' -> out.append(command())
                    c == '&' -> throw Unsupported()
                    c == '~' -> { out.append(' '); i++ }
                    c.isWhitespace() -> { if (out.isNotEmpty() && out.last() != ' ') out.append(' '); i++ }
                    else -> { out.append(c); i++ }
                }
            }
            if (stopAtBrace) throw Unsupported()
            return out.toString()
        }

        private fun expect(c: Char) {
            if (src.getOrNull(i) != c) throw Unsupported()
            i++
        }

                                         
        private fun argument(): String {
            while (i < src.length && src[i].isWhitespace()) i++
            val c = src.getOrNull(i) ?: throw Unsupported()
            return when (c) {
                '{' -> { i++; val inner = sequence(stopAtBrace = true); expect('}'); inner.trim() }
                '\\' -> command()
                else -> { i++; c.toString() }
            }
        }

        private fun script(up: Boolean, arg: String): String {
            val from = if (up) SUP_FROM else SUB_FROM
            val to = if (up) SUP_TO else SUB_TO
            if (arg.isNotEmpty() && arg.all { it in from }) return arg.map { to[from.indexOf(it)] }.joinToString("")
            if (up && arg == "′") return "′"
            if (up && arg == "∘") return "°"
            val mark = if (up) "^" else "_"
            return if (arg.length == 1) mark + arg else "$mark($arg)"
        }

        private fun grouped(s: String): String = if (s.length <= 1 || s.all { it.isLetterOrDigit() }) s else "($s)"

        private fun command(): String {
            i++       
            val start = i
            while (i < src.length && src[i].isLetter()) i++
            if (i == start) {
                                                                                   
                val c = src.getOrNull(i) ?: throw Unsupported()
                i++
                return when (c) {
                    '{', '}', '%', '$', '_', '#', '&' -> c.toString()
                    ',', ';', ':', ' ' -> " "
                    '!' -> ""
                    '|' -> "‖"
                    else -> throw Unsupported()
                }
            }
            val name = src.substring(start, i)
            SYMBOLS[name]?.let { return it }
            return when {
                name in WORDS -> name
                name in IGNORED -> ""
                name in WRAPPERS -> argument()
                name == "frac" || name == "dfrac" || name == "tfrac" -> { val a = argument(); val b = argument(); grouped(a) + "/" + grouped(b) }
                name == "sqrt" -> {
                    val index = if (src.getOrNull(i) == '[') { val end = src.indexOf(']', i); if (end < 0) throw Unsupported(); val n = src.substring(i + 1, end); i = end + 1; n } else ""
                    val body = argument()
                    val root = when (index) { "" -> "√"; "3" -> "∛"; "4" -> "∜"; else -> throw Unsupported() }
                    root + grouped(body)
                }
                name in ACCENTS -> { val a = argument(); if (a.length == 1 || name == "overrightarrow" || name == "vec" || name == "overline") a + ACCENTS.getValue(name) else throw Unsupported() }
                else -> throw Unsupported()
            }
        }
    }
}
