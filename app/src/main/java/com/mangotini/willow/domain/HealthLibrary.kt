package com.mangotini.willow.domain

/** A public health source shown in the app as a text link. */
data class HealthSource(val title: String, val url: String)

/** One short, bundled article. No network is used to read it. */
data class HealthArticle(
    val id: String,
    val title: String,
    val summary: String,
    val paragraphs: List<String>,
    val sources: List<HealthSource>
)

/**
 * The offline health library. Every article is written in plain English and stays on the phone.
 * Figures are only included where they can be checked against the listed public health source.
 * Nothing here is medical advice.
 */
object HealthLibrary {

    const val DISCLAIMER =
        "This is general information, not medical advice. Talk to a GP, nurse, pharmacist or sexual health clinic about your own health."

    // Public health sources. Links open in the phone's browser only when the user taps them.
    val nhsPeriods = HealthSource("NHS – Periods", "https://www.nhs.uk/conditions/periods/")
    val nhsHeavyPeriods = HealthSource("NHS – Heavy periods", "https://www.nhs.uk/conditions/heavy-periods/")
    val nhsPms = HealthSource("NHS – PMS (premenstrual syndrome)", "https://www.nhs.uk/conditions/pre-menstrual-syndrome/")
    val nhsPeriodPain = HealthSource("NHS – Period pain", "https://www.nhs.uk/conditions/period-pain/")
    val nhsContraception = HealthSource("NHS – Contraception", "https://www.nhs.uk/contraception/")
    val nhsTrying = HealthSource("NHS – Trying for a baby", "https://www.nhs.uk/pregnancy/trying-for-a-baby/")
    val nhsMenopause = HealthSource("NHS – Menopause", "https://www.nhs.uk/conditions/menopause/")
    val nhsPcos = HealthSource("NHS – Polycystic ovary syndrome (PCOS)", "https://www.nhs.uk/conditions/polycystic-ovary-syndrome-pcos/")
    val nhsEndometriosis = HealthSource("NHS – Endometriosis", "https://www.nhs.uk/conditions/endometriosis/")
    val nhsFibroids = HealthSource("NHS – Fibroids", "https://www.nhs.uk/conditions/fibroids/")
    val nhsAnaemia = HealthSource("NHS – Iron deficiency anaemia", "https://www.nhs.uk/conditions/iron-deficiency-anaemia/")
    val niceHeavyBleeding = HealthSource(
        "NICE guideline NG88 – Heavy menstrual bleeding",
        "https://www.nice.org.uk/guidance/ng88"
    )
    val niceMenopause = HealthSource(
        "NICE guideline NG23 – Menopause",
        "https://www.nice.org.uk/guidance/ng23"
    )
    val acogAbnormalBleeding = HealthSource(
        "ACOG – Abnormal uterine bleeding",
        "https://www.acog.org/womens-health/faqs/abnormal-uterine-bleeding"
    )
    val acogDysmenorrhea = HealthSource(
        "ACOG – Dysmenorrhea (period pain)",
        "https://www.acog.org/womens-health/faqs/dysmenorrhea"
    )
    val acogObesityPcos = HealthSource(
        "ACOG – Polycystic ovary syndrome",
        "https://www.acog.org/womens-health/faqs/polycystic-ovary-syndrome-pcos"
    )
    val acogPerimenopause = HealthSource(
        "ACOG – Perimenopause",
        "https://www.acog.org/womens-health/faqs/perimenopause"
    )
    val whoContraception = HealthSource(
        "WHO – Family planning and contraception",
        "https://www.who.int/news-room/fact-sheets/detail/family-planning-contraception"
    )

    val articles: List<HealthArticle> = listOf(
        HealthArticle(
            id = "cycle",
            title = "The menstrual cycle and its phases",
            summary = "What happens in the body across a cycle, and why the day you start your period is day 1.",
            paragraphs = listOf(
                "A menstrual cycle starts on the first day of your period. Day 1 is the first day of proper bleeding. The cycle ends on the day before your next period starts.",
                "The first part is the period itself. The womb lining breaks down and leaves the body. For many people this lasts a few days.",
                "Next comes the follicular phase. The body prepares an egg to be released. Energy often rises in this part of the cycle.",
                "Around the middle, ovulation happens: an ovary releases an egg. The egg lives for about a day. The days just before ovulation can be fertile.",
                "After ovulation is the luteal phase. The body waits for a possible pregnancy. Hormone levels change, and many people notice moods, cravings, sore breasts or tiredness. If no pregnancy starts, the next period begins and a new cycle starts.",
                "The hormonal patterns above are described for a typical cycle. Your own cycle can differ, and that can still be normal."
            ),
            sources = listOf(nhsPeriods, acogPerimenopause)
        ),
        HealthArticle(
            id = "normal-range",
            title = "What a normal cycle looks like",
            summary = "Cycle length, period length and how much variation is usual.",
            paragraphs = listOf(
                "A common cycle length is around 28 days, but a wide range is normal. Official guidance describes periods as frequent when they come more often than every 21 days, and infrequent when the gap is longer than 35 days. So a cycle between 21 and 35 days is usually called regular.",
                "A period usually lasts between 2 and 7 days. Some people bleed for a day or two more or less, and that can still be normal for them.",
                "Cycle length can change from month to month. Small changes of a few days are common. A cycle is often called irregular when the length moves by more than about 7 days, or when periods are missed.",
                "Cycles can be different at the start of your periods, after pregnancy or breastfeeding, around perimenopause, and during times of stress or illness. Being very underweight, over-exercising or losing weight quickly can also change cycles.",
                "Blood colour and clots: darker blood at the start or end is common. Small clots can be normal. See a GP if clots are larger than a 10 pence coin, or if your bleeding is very heavy or gets heavier.",
                "When to ask for help: periods that are getting heavier, very painful, or further apart than 35 days; bleeding between periods; or bleeding after sex."
            ),
            sources = listOf(nhsPeriods, nhsHeavyPeriods, acogAbnormalBleeding)
        ),
        HealthArticle(
            id = "symptoms",
            title = "Common symptoms and what they can mean",
            summary = "Cramps, headaches, bloating, breast tenderness, cravings and tiredness across the cycle.",
            paragraphs = listOf(
                "Many symptoms follow the hormonal changes of the cycle. Logging them helps you see your own pattern, and helps a GP if you decide to talk to one.",
                "Cramps are caused by the womb tightening. A warm bath, a hot water bottle or gentle movement helps many people. Painkillers such as ibuprofen can help some, if they are safe for you. Very painful periods that stop you doing normal things are not something you just have to put up with.",
                "Headaches and migraine can happen at any time but often appear just before a period. Bloating, fluid changes and tender breasts are also common in the days before bleeding starts. They usually ease once the period begins.",
                "Cravings and changes in appetite are common before a period. Some people feel more hungry, others feel less hungry. Regular meals and enough sleep can help with cravings.",
                "Spotting or discharge: clear, slippery discharge like raw egg white is common near ovulation. White or yellowish thicker discharge can be normal too. Any discharge that smells strong, itches, or comes with pain is worth checking.",
                "See a GP if a symptom is new and sudden, very painful, getting worse each month, or stops you from working, studying or sleeping."
            ),
            sources = listOf(nhsPeriods, nhsPms, acogDysmenorrhea)
        ),
        HealthArticle(
            id = "pms-pmdd",
            title = "PMS and PMDD",
            summary = "Premenstrual syndrome, and the more serious form called PMDD.",
            paragraphs = listOf(
                "PMS means premenstrual syndrome. It is a mix of physical and emotional symptoms in the days before a period, which usually ease once the period starts or soon after.",
                "Common PMS symptoms: mood swings, irritability, low mood, anxiety, tiredness, bloating, sore breasts, headaches and food cravings. Symptoms can range from mild to strong enough to affect daily life.",
                "PMDD means premenstrual dysphoric disorder. It is a much less common and more severe form. The mood symptoms are strong and can include marked sadness, anger, anxiety or hopelessness in the week or so before a period. They usually go away once the period starts. PMDD is not weakness, and it can be treated.",
                "What helps: regular sleep, gentle exercise, less alcohol and caffeine, and talking to people you trust. A GP or gynaecologist can discuss options such as contraception that suits you, or other treatments.",
                "What to bring to a GP: a few months of logs. Willow's Cycles screen and clinic summary can show the pattern. Treatment for both PMS and PMDD is based on the pattern across your cycles, not on one bad day.",
                "Get help sooner if you feel hopeless or have thoughts of harming yourself, or if PMS is making it hard to work or care for yourself. Your GP can help, and urgent help is available through NHS 111."
            ),
            sources = listOf(nhsPms, acogDysmenorrhea)
        ),
        HealthArticle(
            id = "contraception",
            title = "Contraception basics",
            summary = "Clear facts about birth control, and why a period app is not one.",
            paragraphs = listOf(
                "Willow is not contraception. A period app cannot stop a pregnancy. The fertile window in this app is an estimate from dates you log, and it can be wrong. Cycles change for many reasons.",
                "There are many methods. Some are hormonal (for example the pill, the implant, the injection, the patch, the ring or a hormonal coil). Some are not (for example condoms, a copper coil, or male and female sterilisation). Emergency contraception is available if you need it soon after sex.",
                "Methods differ in how well they work and in side effects. A clinic can help you pick one that fits your health, your routine and your plans. Many methods are free on the NHS.",
                "Condoms are the only method that also helps protect against sexually transmitted infections.",
                "How to get it: a GP surgery, a sexual health clinic, a community contraceptive clinic, or a pharmacy. Some areas offer online services. The NHS page below lists all the options.",
                "NHS contraception guidance is linked below."
            ),
            sources = listOf(nhsContraception, whoContraception)
        ),
        HealthArticle(
            id = "fertility",
            title = "Fertility and ovulation basics",
            summary = "How ovulation works, what the fertile window means, and why the app says it is an estimate.",
            paragraphs = listOf(
                "You can only get pregnant in the days around ovulation. Ovulation is when an ovary releases an egg. The egg lives for about a day, but sperm can live in the body for several days. That is why the days just before ovulation matter too.",
                "The app makes its best guess at your fertile window using the dates you log. It counts back from your expected next period, using a typical luteal phase. When your cycles vary, it shows a range instead of one day.",
                "These dates are estimates, not facts. They can be wrong, especially if your cycles are irregular, if you are ill or stressed, or if you are just starting or ending your periods. Use them as a guide only, and never as contraception.",
                "Signs you can notice yourself: clear, slippery discharge like raw egg white near ovulation. An LH test turns positive about 1 to 2 days before ovulation for many people. Body temperature often goes up slightly after ovulation, but it is a late sign for planning a pregnancy.",
                "If you are trying to conceive, the NHS advises having regular sex. Health advice for both partners includes not smoking, limiting alcohol and keeping to a healthy weight for you. A GP can give advice if you have been trying for a year without a pregnancy (or six months if you are 35 or older), or sooner if your periods are very irregular, very painful, or missing.",
                "The app's fertile window is an estimate. It is not medical advice and it is not a fertility test."
            ),
            sources = listOf(nhsTrying, whoContraception, nhsPeriods)
        ),
        HealthArticle(
            id = "see-gp",
            title = "When to see a GP",
            summary = "Signs that are worth checking: heavy bleeding, very painful periods, bleeding between periods and more.",
            paragraphs = listOf(
                "Periods change, and many changes are harmless. Still, some signs are worth checking with a GP or nurse. A check does not mean something is seriously wrong. It just gets the right help early.",
                "Heavy bleeding. Guidance says to see a doctor if bleeding is heavy enough to affect your life, for example if you need to change pads or tampons every 1 to 2 hours, if you pass large clots (bigger than a 10 pence coin), if bleeding lasts more than 7 days, or if you feel very tired or out of breath with it.",
                "Very painful periods. Cramps are common, but pain that stops you working, studying or sleeping, or pain that is getting worse each month, is worth a check.",
                "Bleeding between periods, or after sex. Any bleeding between regular periods, especially after sex or after the menopause, should be checked.",
                "Missed periods. A missed period can have many causes, including pregnancy, stress, weight change, exercise or hormones. If you are not pregnant and your periods are 35 days apart or more, or missing for 3 months or more, see a GP.",
                "Sudden changes. Periods that suddenly become much heavier, much closer together, or much more painful than usual. Also talk to a GP if you feel dizzy, very tired or short of breath during a period.",
                "In an emergency: very heavy bleeding with severe pain, fainting, or chest pain and shortness of breath needs urgent care. Call 999 or go to A&E.",
                "This is general information, not medical advice."
            ),
            sources = listOf(nhsHeavyPeriods, nhsPeriods, niceHeavyBleeding, acogAbnormalBleeding)
        ),
        HealthArticle(
            id = "pcos-endometriosis-fibroids",
            title = "PCOS, endometriosis and fibroids at a simple level",
            summary = "Three common conditions that can affect periods, and what they do.",
            paragraphs = listOf(
                "PCOS (polycystic ovary syndrome) is a common condition linked to hormone levels. It can cause irregular or missing periods, acne, weight changes and extra hair growth. Many people with PCOS still get pregnant, sometimes with help. PCOS is often managed with contraception that suits you, changes in diet and movement, or other medicines. A GP can arrange tests.",
                "Endometriosis is when tissue like the lining of the womb grows in other places inside the body. It can cause very painful periods, pain during or after sex, pain going to the toilet, bloating and tiredness. It can take years to be diagnosed, so it helps to describe your pain clearly and to keep a diary. Willow's clinic summary can help you show the pattern.",
                "Fibroids are non-cancerous growths in the muscle of the womb. Many people have no symptoms. Others get heavy or long periods, pelvic pressure, or pain. There are several treatments, and a GP or gynaecologist can discuss them.",
                "None of these can be diagnosed from an app. If your periods are regularly very painful or heavy, or your cycles are very irregular, ask a GP about them. It is fine to say you would like to be checked.",
                "This is general information, not medical advice."
            ),
            sources = listOf(nhsPcos, nhsEndometriosis, nhsFibroids, acogObesityPcos, acogDysmenorrhea)
        ),
        HealthArticle(
            id = "perimenopause",
            title = "Perimenopause and menopause basics",
            summary = "What changes as periods come to an end, and which signs to track.",
            paragraphs = listOf(
                "Menopause is the point when periods have stopped for 12 months in a row, and no other cause is found. It usually happens between the ages of 45 and 55 in the UK. Perimenopause is the time before that, when periods may change and symptoms can start. It can last several years.",
                "Signs you might notice: periods that get closer together or further apart, lighter or heavier bleeding, missed months, hot flushes, night sweats, trouble sleeping, mood changes, brain fog, vaginal dryness, low sex drive, and joint aches.",
                "Willow's menopause mode lets you log hot flushes, night sweats, sleep, mood and cycle changes, and shows trends over time. Cycle predictions still use the dates you log, but they will be less steady when cycles change. That is expected and not a mistake.",
                "What can help: layers of clothing, a cool bedroom, regular movement, and sleep routines. For many people, hormone replacement therapy (HRT) and other treatments can ease symptoms. A GP or menopause clinic can talk you through the risks and benefits for you.",
                "See a GP if you have bleeding after the menopause, bleeding between periods, very heavy periods, or symptoms that badly affect your life.",
                "This is general information, not medical advice."
            ),
            sources = listOf(nhsMenopause, niceMenopause, acogPerimenopause)
        ),
        HealthArticle(
            id = "iron-tiredness",
            title = "Iron and period-related tiredness",
            summary = "Why heavy periods can lead to low iron, and which signs to watch.",
            paragraphs = listOf(
                "Bleeding during a period removes iron from the body. For most people this is easy to replace with food. If your periods are heavy or long, iron levels can slowly go down, and iron deficiency anaemia can develop.",
                "Signs can include feeling very tired, unusual shortness of breath, a fast or odd heartbeat, pale skin, headaches, and finding it hard to concentrate. Some people crave non-food items like ice or paper; this is called pica and is worth mentioning.",
                "Foods rich in iron include lean meat, dark leafy greens, beans and lentils, nuts, and breakfast cereal with added iron. Vitamin C (for example from fruit or vegetables) helps the body take in iron from plant foods. Tea and coffee with a meal can reduce how much iron you take in.",
                "Iron tablets are only safe for some people, and too much iron can be harmful. If you think your periods are making you tired, see a GP. A blood test can check your iron levels, and the GP can tell you whether to take a supplement.",
                "Willow cannot test your iron. It can help you show a GP how heavy and how long your periods are.",
                "This is general information, not medical advice."
            ),
            sources = listOf(nhsAnaemia, nhsHeavyPeriods)
        ),
        HealthArticle(
            id = "what-your-data-can-tell-you",
            title = "What your data can and cannot tell you",
            summary = "The app works from the days you log. Here is what it can show, and where its limits are.",
            paragraphs = listOf(
                "What Willow can tell you: the days you logged a period, how long your cycles have been, the average and variation, plain-English reasons for each prediction, and an estimate range. It can also show trends in symptoms, sleep, pain and mood, and make a summary you can share with a GP.",
                "What it cannot tell you: whether you ovulated, whether you are fertile today, whether you are pregnant, whether you have a health condition, or what your hormone levels are. It cannot diagnose anything. It has no access to your body, your test results or your medical records.",
                "Estimates get better with more logs, but they are never certain. Cycles change with stress, illness, travel, weight, sleep and life stages. When the history is too irregular, the app says so instead of pretending to be sure.",
                "The app is not contraception and not a pregnancy test. It does not collect data on a server. Your logs stay on this phone, and nothing leaves it unless you share a file yourself.",
                "If something feels wrong, you can trust your own body and talk to a health professional, even if the app shows nothing unusual.",
                "This is general information, not medical advice."
            ),
            sources = listOf(nhsPeriods, acogAbnormalBleeding, niceHeavyBleeding)
        )
    )

    fun articleById(id: String): HealthArticle? = articles.firstOrNull { it.id == id }

    val allSources: List<HealthSource> = listOf(
        nhsPeriods, nhsHeavyPeriods, nhsPms, nhsPeriodPain, nhsContraception, nhsTrying, nhsMenopause, nhsPcos,
        nhsEndometriosis, nhsFibroids, nhsAnaemia, niceHeavyBleeding, niceMenopause,
        acogAbnormalBleeding, acogDysmenorrhea, acogObesityPcos, acogPerimenopause, whoContraception
    )
}
