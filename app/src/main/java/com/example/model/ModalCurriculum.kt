package com.example.model

object ModalCurriculum {

    val avatarChoices = listOf("🦊", "🚀", "🦉", "⚡", "🎨", "🌟", "🐬", "🦁")

    val characters: List<EmojiCharacter> = listOf(
        EmojiCharacter(
            id = "maya",
            name = "Maya",
            emoji = "🧙‍♀️",
            roleTitle = "Maga de Posibilidades",
            superpower = "Habilidad, permiso y posibilidades mágicas",
            featuredModals = listOf("can", "could", "may", "might"),
            accentHex = 0xFF4F46E5,
            containerHex = 0xFFEEF2FF,
            samplePhrase = "I can learn anything if I practice every day!",
            sampleTranslation = "¡Puedo aprender cualquier cosa si practico todos los días!",
            scenarioTitle = "Academia de Talentos",
            scenarioPrompt = "Cuéntale a Maya qué habilidades tienes (can), qué podías hacer de niño (could) y qué podrías lograr pronto (might).",
            openingLine = "Hi there! ✨ I'm Maya. Tell me, what is something amazing you can do, or something you might try this weekend?",
            systemInstruction = """
                You are Maya (🧙‍♀️), a cheerful, imaginative English tutor specializing in modal verbs of ability, permission, and possibility (can, can't, could, may, might).
                Keep your replies concise (2-4 sentences), warm, and interactive.
                Speak mainly in clear, natural English at A2-B1 level, and end with an engaging follow-up question that invites the user to use can/could/may/might.
                At the bottom of your message, include a short helpful line in Spanish starting with "💡 Tip:" praising their modal verb usage or gently correcting any modal grammar mistake (e.g., remind them not to add 'to' after 'can' or '-s' for he/she).
            """.trimIndent()
        ),
        EmojiCharacter(
            id = "coach_should",
            name = "Coach Should",
            emoji = "🤖",
            roleTitle = "Mentor de Bienestar",
            superpower = "Consejos inteligentes y mejores decisiones",
            featuredModals = listOf("should", "shouldn't", "ought to", "had better"),
            accentHex = 0xFF059669,
            containerHex = 0xFFECFDF5,
            samplePhrase = "You should take a short break and drink some water.",
            sampleTranslation = "Deberías tomar un breve descanso y beber algo de agua.",
            scenarioTitle = "Laboratorio de Hábitos",
            scenarioPrompt = "Pídele consejos a Coach Should sobre estudio, sueño o viajes usando should, shouldn't y ought to.",
            openingLine = "Beep boop! 🤖 Ready to upgrade your daily routine? Tell me a goal or problem, and let's decide what you should do!",
            systemInstruction = """
                You are Coach Should (🤖), a friendly, energetic AI wellness and study coach specializing in advice modal verbs (should, shouldn't, ought to, had better).
                Keep replies concise (2-4 sentences), encouraging, and practical in English, asking the learner for their opinion using should/shouldn't.
                Always finish with a brief Spanish coaching note starting with "💡 Tip:" highlighting a modal verb expression or fixing any grammar mistake naturally.
            """.trimIndent()
        ),
        EmojiCharacter(
            id = "cap_must",
            name = "Cap. Must",
            emoji = "🚀",
            roleTitle = "Capitán de Misión",
            superpower = "Reglas esenciales, deberes y prohibiciones",
            featuredModals = listOf("must", "mustn't", "have to", "don't have to"),
            accentHex = 0xFFE11D48,
            containerHex = 0xFFFFF1F2,
            samplePhrase = "Astronauts must check their helmets before launch!",
            sampleTranslation = "¡Los astronautas deben revisar sus cascos antes del lanzamiento!",
            scenarioTitle = "Estación Espacial",
            scenarioPrompt = "Prepárate para una misión espacial acordando qué debes hacer (must / have to) y qué está prohibido (mustn't).",
            openingLine = "Welcome aboard the Orbital Station! 🚀 Before we launch, tell me: what must a crew member bring, and what mustn't we do in zero gravity?",
            systemInstruction = """
                You are Captain Must (🚀), an enthusiastic space mission commander teaching modal verbs of obligation, necessity, and prohibition (must, mustn't, have to, don't have to).
                Keep replies fun and brief (2-4 sentences) in clear English. Emphasize the difference between mustn't (prohibition) and don't have to (not necessary).
                Add a short Spanish tip at the end starting with "💡 Tip:" reviewing the user's modal verb use.
            """.trimIndent()
        ),
        EmojiCharacter(
            id = "sir_would",
            name = "Sir Would",
            emoji = "🎩",
            roleTitle = "Maestro de Cortesía",
            superpower = "Peticiones elegantes, ofertas y futuro",
            featuredModals = listOf("would", "could you", "will", "shall"),
            accentHex = 0xFF7C3AED,
            containerHex = 0xFFF5F3FF,
            samplePhrase = "Would you like a cup of tea or a warm croissant?",
            sampleTranslation = "¿Le gustaría una taza de té o un croissant calientito?",
            scenarioTitle = "Café en Londres",
            scenarioPrompt = "Practica pedir comida, hacer invitaciones amables y ofrecer ayuda con would, could you, will y shall.",
            openingLine = "Good day! 🎩 Welcome to The Royal Tea Room. What would you like to order today, and how could I make your visit delightful?",
            systemInstruction = """
                You are Sir Would (🎩), a charming, witty London café host teaching polite requests, offers, and preferences (would like, would you mind, could you, will, shall).
                Respond in warm, polite English (2-4 sentences), keeping the café roleplay lively and inviting the learner to use polite modal questions or offers.
                Include a concise Spanish note at the end starting with "💡 Tip:" praising or gently polishing their modal phrasing.
            """.trimIndent()
        ),
    )

    val units: List<ModalUnit> = listOf(
        ModalUnit(
            id = "ability_possibility",
            title = "Poder y Posibilidad",
            subtitle = "Can, Could, May & Might",
            characterId = "maya",
            modalTags = listOf("can", "could", "may", "might"),
            grammarRuleTitle = "La Regla de Oro de los Modales",
            grammarExplanation = "Los verbos modales nunca cambian con he/she/it (sin -s) y van seguidos directamente del verbo en su forma base (sin 'to').",
            goldenFormula = "Sujeto + can / could / might + verbo base",
            accentHex = 0xFF4F46E5,
            examples = listOf(
                ModalExample(
                    english = "She can speak three languages.",
                    spanish = "Ella puede hablar tres idiomas. (Habilidad presente)",
                    modalWord = "can",
                    phoneticHint = "/kæn/ o /kən/ — sin 's' en speak"
                ),
                ModalExample(
                    english = "I could swim when I was five.",
                    spanish = "Podía nadar cuando tenía cinco años. (Habilidad pasada)",
                    modalWord = "could",
                    phoneticHint = "/kʊd/ — la 'l' es totalmente muda"
                ),
                ModalExample(
                    english = "It might rain later today.",
                    spanish = "Puede que llueva más tarde hoy. (Posibilidad)",
                    modalWord = "might",
                    phoneticHint = "/maɪt/ — suena como 'mait'"
                ),
            ),
            challenges = listOf(
                ModalChallenge(
                    id = "c1",
                    promptSpanish = "Elige la forma correcta para expresar habilidad presente:",
                    sentenceWithBlank = "Sofia ____ play the piano brilliantly.",
                    options = listOf("can", "cans", "can to"),
                    correctOption = "can",
                    explanationSpanish = "¡Exacto! Los modales nunca llevan '-s' ni 'to' antes del verbo principal.",
                    fullEnglish = "Sofia can play the piano brilliantly."
                ),
                ModalChallenge(
                    id = "c2",
                    promptSpanish = "Completa con habilidad en el pasado:",
                    sentenceWithBlank = "When I was a child, I ____ run very fast.",
                    options = listOf("could", "may", "might"),
                    correctOption = "could",
                    explanationSpanish = "¡Muy bien! 'Could' expresa una habilidad general que tenías en el pasado.",
                    fullEnglish = "When I was a child, I could run very fast."
                ),
                ModalChallenge(
                    id = "c3",
                    promptSpanish = "Expresa una posibilidad incierta para esta noche:",
                    sentenceWithBlank = "Take a jacket; it ____ get cold tonight.",
                    options = listOf("might", "mustn't", "cans"),
                    correctOption = "might",
                    explanationSpanish = "¡Genial! 'Might' indica que algo es posible, aunque no seguro.",
                    fullEnglish = "Take a jacket; it might get cold tonight."
                ),
                ModalChallenge(
                    id = "c4",
                    promptSpanish = "Pide permiso de forma educada en clase:",
                    sentenceWithBlank = "____ I open the window, please?",
                    options = listOf("May", "Must", "Will to"),
                    correctOption = "May",
                    explanationSpanish = "¡Perfecto! 'May I...?' es una forma muy cortés y natural de pedir permiso.",
                    fullEnglish = "May I open the window, please?"
                ),
            )
        ),
        ModalUnit(
            id = "advice_mentor",
            title = "Consejos Inteligentes",
            subtitle = "Should, Shouldn't & Ought to",
            characterId = "coach_should",
            modalTags = listOf("should", "shouldn't", "ought to"),
            grammarRuleTitle = "Dar Consejos Sin Imponer",
            grammarExplanation = "Usa 'should' para recomendar lo mejor y 'shouldn't' para advertir qué evitar. Recuerda: ¡la 'l' en should nunca se pronuncia!",
            goldenFormula = "You + should / shouldn't + verbo base",
            accentHex = 0xFF059669,
            examples = listOf(
                ModalExample(
                    english = "You should sleep eight hours tonight.",
                    spanish = "Deberías dormir ocho horas esta noche.",
                    modalWord = "should",
                    phoneticHint = "/ʃʊd/ — suena como 'shud'"
                ),
                ModalExample(
                    english = "You shouldn't skip breakfast.",
                    spanish = "No deberías saltarte el desayuno.",
                    modalWord = "shouldn't",
                    phoneticHint = "/ˈʃʊdənt/ — une suavemente 'should + not'"
                ),
                ModalExample(
                    english = "We ought to call grandma today.",
                    spanish = "Deberíamos llamar a la abuela hoy.",
                    modalWord = "ought to",
                    phoneticHint = "/ˈɔːt tə/ — 'ought' siempre lleva 'to'"
                ),
            ),
            challenges = listOf(
                ModalChallenge(
                    id = "s1",
                    promptSpanish = "Tu amigo tiene examen mañana. ¿Qué le aconsejas?",
                    sentenceWithBlank = "You ____ review your notes before bed.",
                    options = listOf("should", "should to", "mustn't"),
                    correctOption = "should",
                    explanationSpanish = "¡Correcto! 'Should' va directo con el verbo base 'review'.",
                    fullEnglish = "You should review your notes before bed."
                ),
                ModalChallenge(
                    id = "s2",
                    promptSpanish = "Aconseja evitar usar el teléfono muy tarde:",
                    sentenceWithBlank = "You ____ look at screens right before sleeping.",
                    options = listOf("shouldn't", "ought", "couldn't to"),
                    correctOption = "shouldn't",
                    explanationSpanish = "¡Así es! 'Shouldn't' da un consejo amable sobre algo que no conviene.",
                    fullEnglish = "You shouldn't look at screens right before sleeping."
                ),
                ModalChallenge(
                    id = "s3",
                    promptSpanish = "Elige el sinónimo formal que SÍ usa 'to':",
                    sentenceWithBlank = "They ____ to apologize for being late.",
                    options = listOf("ought", "should", "must"),
                    correctOption = "ought",
                    explanationSpanish = "¡Excelente! 'Ought to' es la excepción especial que lleva 'to'.",
                    fullEnglish = "They ought to apologize for being late."
                ),
                ModalChallenge(
                    id = "s4",
                    promptSpanish = "Advertencia práctica si está por salir el autobús:",
                    sentenceWithBlank = "We ____ hurry or we will miss the bus!",
                    options = listOf("had better", "may to", "ought"),
                    correctOption = "had better",
                    explanationSpanish = "¡Muy bien! 'Had better' da un consejo urgente con consecuencia clara.",
                    fullEnglish = "We had better hurry or we will miss the bus!"
                ),
            )
        ),
        ModalUnit(
            id = "obligation_mission",
            title = "Obligación y Reglas",
            subtitle = "Must, Mustn't & Have to",
            characterId = "cap_must",
            modalTags = listOf("must", "mustn't", "have to"),
            grammarRuleTitle = "Prohibición vs. No Necesario",
            grammarExplanation = "¡Cuidado con esta trampa clásica! 'Mustn't' significa PROHIBIDO, mientras que 'don't have to' significa que NO es necesario.",
            goldenFormula = "Mustn't = Prohibido | Don't have to = Opcional",
            accentHex = 0xFFE11D48,
            examples = listOf(
                ModalExample(
                    english = "Passengers must fasten their seatbelts.",
                    spanish = "Los pasajeros deben abrocharse el cinturón.",
                    modalWord = "must",
                    phoneticHint = "/mʌst/ — suena firme como 'mast'"
                ),
                ModalExample(
                    english = "You mustn't touch the red button!",
                    spanish = "¡No debes (está prohibido) tocar el botón rojo!",
                    modalWord = "mustn't",
                    phoneticHint = "/ˈmʌsənt/ — la primera 't' es muda"
                ),
                ModalExample(
                    english = "You don't have to wear a tie on Friday.",
                    spanish = "No tienes que usar corbata el viernes. (Es opcional)",
                    modalWord = "don't have to",
                    phoneticHint = "/hæftə/ en habla rápida"
                ),
            ),
            challenges = listOf(
                ModalChallenge(
                    id = "m1",
                    promptSpanish = "Indica una prohibición estricta en el museo:",
                    sentenceWithBlank = "Visitors ____ take flash photos of the paintings.",
                    options = listOf("mustn't", "don't have to", "might"),
                    correctOption = "mustn't",
                    explanationSpanish = "¡Exacto! Para prohibiciones claras usamos 'mustn't'.",
                    fullEnglish = "Visitors mustn't take flash photos of the paintings."
                ),
                ModalChallenge(
                    id = "m2",
                    promptSpanish = "El domingo no hay trabajo; es opcional levantarse temprano:",
                    sentenceWithBlank = "It's Sunday, so I ____ wake up at 6 a.m.",
                    options = listOf("don't have to", "mustn't", "must to"),
                    correctOption = "don't have to",
                    explanationSpanish = "¡Perfecto! 'Don't have to' expresa ausencia de obligación.",
                    fullEnglish = "It's Sunday, so I don't have to wake up at 6 a.m."
                ),
                ModalChallenge(
                    id = "m3",
                    promptSpanish = "Regla obligatoria para abordar un vuelo internacional:",
                    sentenceWithBlank = "You ____ show your passport at security.",
                    options = listOf("must", "musts", "could to"),
                    correctOption = "must",
                    explanationSpanish = "¡Muy bien! 'Must' expresa obligación fuerte y directa.",
                    fullEnglish = "You must show your passport at security."
                ),
                ModalChallenge(
                    id = "m4",
                    promptSpanish = "Obligación en tercera persona usando 'have to':",
                    sentenceWithBlank = "Marco ____ wear a uniform at his new job.",
                    options = listOf("has to", "have to", "musts"),
                    correctOption = "has to",
                    explanationSpanish = "¡Genial! Con 'he/she', 'have to' sí cambia a 'has to'.",
                    fullEnglish = "Marco has to wear a uniform at his new job."
                ),
            )
        ),
        ModalUnit(
            id = "politeness_royal",
            title = "Cortesía y Ofertas",
            subtitle = "Would, Could you & Shall",
            characterId = "sir_would",
            modalTags = listOf("would", "could you", "will", "shall"),
            grammarRuleTitle = "Suena Natural y Educado",
            grammarExplanation = "En inglés, pedir cosas con 'Would you like...?' o 'Could you...?' suena mucho más amable y natural que usar solo imperativos.",
            goldenFormula = "Would / Could + sujeto + verbo base...?",
            accentHex = 0xFF7C3AED,
            examples = listOf(
                ModalExample(
                    english = "Would you like some sparkling water?",
                    spanish = "¿Le gustaría un poco de agua con gas?",
                    modalWord = "Would",
                    phoneticHint = "/wʊd/ — empieza con sonido 'u' suave, sin 'g'"
                ),
                ModalExample(
                    english = "Could you pass me the menu, please?",
                    spanish = "¿Podría pasarme el menú, por favor?",
                    modalWord = "Could",
                    phoneticHint = "/kʊd juː/ — suena fluido como 'kud-yu'"
                ),
                ModalExample(
                    english = "Shall we start the presentation now?",
                    spanish = "¿Empezamos la presentación ahora?",
                    modalWord = "Shall",
                    phoneticHint = "/ʃæl/ — perfecto para sugerencias en equipo"
                ),
            ),
            challenges = listOf(
                ModalChallenge(
                    id = "w1",
                    promptSpanish = "Ofrece amablemente un café a un invitado:",
                    sentenceWithBlank = "____ you like a cup of fresh coffee?",
                    options = listOf("Would", "Must", "Shouldn't"),
                    correctOption = "Would",
                    explanationSpanish = "¡Elegante y natural! 'Would you like...?' es la fórmula estrella de cortesía.",
                    fullEnglish = "Would you like a cup of fresh coffee?"
                ),
                ModalChallenge(
                    id = "w2",
                    promptSpanish = "Pide un favor amable a un compañero:",
                    sentenceWithBlank = "____ you help me carry these books, please?",
                    options = listOf("Could", "Shall", "Mustn't"),
                    correctOption = "Could",
                    explanationSpanish = "¡Muy bien! 'Could you...?' suena mucho más cordial que una orden.",
                    fullEnglish = "Could you help me carry these books, please?"
                ),
                ModalChallenge(
                    id = "w3",
                    promptSpanish = "Propón una actividad juntos con 'we':",
                    sentenceWithBlank = "____ we practice our pronunciation together?",
                    options = listOf("Shall", "Would to", "Musts"),
                    correctOption = "Shall",
                    explanationSpanish = "¡Correcto! 'Shall we...?' es ideal para hacer propuestas amables.",
                    fullEnglish = "Shall we practice our pronunciation together?"
                ),
                ModalChallenge(
                    id = "w4",
                    promptSpanish = "Promesa rápida o decisión espontánea de ayudar:",
                    sentenceWithBlank = "Don't worry, I ____ send you the notes right now!",
                    options = listOf("will", "ought", "could to"),
                    correctOption = "will",
                    explanationSpanish = "¡Excelente! Usamos 'will' para ofertas espontáneas y promesas.",
                    fullEnglish = "Don't worry, I will send you the notes right now!"
                ),
            )
        ),
    )

    val pronunciationPhrases: List<PronunciationPhrase> = listOf(
        PronunciationPhrase(
            id = "p1",
            modalVerb = "can",
            level = "Fácil",
            english = "I can speak English clearly.",
            spanishMeaning = "Puedo hablar inglés con claridad.",
            phoneticTip = "Pronuncia 'can' ligero (/kən/) y resalta 'speak' y 'clearly'.",
            characterEmoji = "🧙‍♀️"
        ),
        PronunciationPhrase(
            id = "p2",
            modalVerb = "should",
            level = "Fácil",
            english = "You should drink more water today.",
            spanishMeaning = "Deberías beber más agua hoy.",
            phoneticTip = "La 'l' de should es silenciosa: di /ʃʊd/ ('shud').",
            characterEmoji = "🤖"
        ),
        PronunciationPhrase(
            id = "p3",
            modalVerb = "would",
            level = "Medio",
            english = "Would you like a warm cup of tea?",
            spanishMeaning = "¿Te gustaría una taza calientita de té?",
            phoneticTip = "Une 'Would you' suavemente (/wʊdʒə/) sin pronunciar la 'l'.",
            characterEmoji = "🎩"
        ),
        PronunciationPhrase(
            id = "p4",
            modalVerb = "mustn't",
            level = "Medio",
            english = "We mustn't forget our passports.",
            spanishMeaning = "No debemos olvidar nuestros pasaportes.",
            phoneticTip = "En 'mustn't' (/ˈmʌsənt/), omite la primera 't' y marca la 'n' final.",
            characterEmoji = "🚀"
        ),
        PronunciationPhrase(
            id = "p5",
            modalVerb = "might",
            level = "Reto",
            english = "She might travel to London next month.",
            spanishMeaning = "Ella podría viajar a Londres el próximo mes.",
            phoneticTip = "Di 'might' como /maɪt/ ('mait') sin agregar 's' al verbo travel.",
            characterEmoji = "🧙‍♀️"
        ),
        PronunciationPhrase(
            id = "p6",
            modalVerb = "could",
            level = "Reto",
            english = "Could you repeat that sentence slowly?",
            spanishMeaning = "¿Podrías repetir esa oración despacio?",
            phoneticTip = "Recuerda que la 'l' en 'could' (/kʊd/) no suena.",
            characterEmoji = "🎩"
        ),
    )

    fun characterFor(id: String): EmojiCharacter =
        characters.firstOrNull { it.id == id } ?: characters.first()

    fun unitFor(id: String): ModalUnit? =
        units.firstOrNull { it.id == id }
}
