package com.madhusiri.app

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.edit
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: SharedPreferences
    private val handler = Handler(Looper.getMainLooper())
    private val repo = DemoRepository()

    private var selectedRole = UserRole.BEEKEEPER
    private var selectedTab = MainTab.Home
    private var userName = "Madhu"
    private var village = "Mandya"
    private var phoneNumber = ""
    private var language = "English"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("madhu_siri", MODE_PRIVATE)
        selectedRole = try {
            UserRole.valueOf(prefs.getString("role", UserRole.BEEKEEPER.name)!!)
        } catch (_: Exception) {
            UserRole.BEEKEEPER
        }
        userName = prefs.getString("name", "Madhu") ?: "Madhu"
        village = prefs.getString("village", "Mandya") ?: "Mandya"
        phoneNumber = prefs.getString("phone", "") ?: ""
        language = prefs.getString("language", "English") ?: "English"

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (selectedTab != MainTab.Home) {
                    selectedTab = MainTab.Home
                    showDashboard()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })

        showSplash()
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }

    private fun showSplash() {
        val root = FrameLayout(this)
        root.background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(HONEY_GOLD, HIVE_BROWN)
        )

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(32), dp(32), dp(32), dp(32))
        }
        content.addView(HoneyLogoView(this), LinearLayout.LayoutParams(dp(128), dp(128)))
        content.addView(title("Madhu-Siri", 36, Color.WHITE, Gravity.CENTER).apply {
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        })
        content.addView(label("Protecting Pollinators. Empowering Farmers.", 16, Color.WHITE, Gravity.CENTER))
        root.addView(content, FrameLayout.LayoutParams(-1, -1))

        val bee = TextView(this).apply {
            text = "🐝"
            textSize = 24f
        }
        root.addView(bee, FrameLayout.LayoutParams(dp(48), dp(48), Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(16)
            bottomMargin = dp(80)
        })
        bee.animate().translationX(dp(280).toFloat()).translationY(-dp(130).toFloat()).setDuration(1800).start()

        setContentView(root)
        handler.postDelayed({
            if (!isFinishing && !isDestroyed) {
                if (prefs.getBoolean("profileSaved", false)) showDashboard() else showOnboarding(0)
            }
        }, 2200)
    }

    private fun showOnboarding(page: Int) {
        val slides = listOf(
            OnboardingSlide("Protect Your Bees", "Get instant alerts when farmers spray pesticides nearby.", "spray"),
            OnboardingSlide("Map Your Hives", "Pin hive locations and track colony health from one place.", "map"),
            OnboardingSlide("Build Community Trust", "Connect beekeepers and farmers for better harvests.", "handshake")
        )
        val slide = slides[page]
        val root = screenContainer("Madhu-Siri", "Protecting Pollinators. Empowering Farmers.", false)
        val body = root.findViewWithTag<LinearLayout>("body")

        val skip = smallAction("Skip") { showLogin() }
        body.addView(skip, LinearLayout.LayoutParams(-1, dp(42)))
        body.addView(IllustrationView(this).apply { kind = slide.kind }, LinearLayout.LayoutParams(-1, dp(240)))
        body.addView(title(slide.title, 28, BEE_BLACK, Gravity.CENTER))
        body.addView(label(slide.description, 16, MUTED, Gravity.CENTER).withMargins(top = 8))
        body.addView(dots(page).withMargins(top = 24))
        body.addView(primaryButton(if (page == 2) "Get Started" else "Next") {
            if (page == 2) showLogin() else showOnboarding(page + 1)
        }.withMargins(top = 24), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showLogin() {
        val root = screenContainer("Welcome to Madhu-Siri", "Login with your mobile number", false)
        val body = root.findViewWithTag<LinearLayout>("body")
        body.gravity = Gravity.CENTER_HORIZONTAL
        body.addView(HoneyLogoView(this), LinearLayout.LayoutParams(dp(96), dp(96)))

        val phone = input("Mobile Number", "10 digit number", InputType.TYPE_CLASS_PHONE)
        phone.setText(phoneNumber)
        val lang = spinner(listOf("English", "Hindi", "Kannada"), language)
        lang.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                language = parent?.getItemAtPosition(position).toString()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        body.addView(fieldLabel("Mobile Number (+91)").withMargins(top = 18))
        body.addView(phone)
        body.addView(fieldLabel("Language").withMargins(top = 16))
        body.addView(lang, LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(primaryButton("Send OTP") {
            val number = phone.text.toString().trim()
            if (number.length != 10 || number.any { !it.isDigit() }) {
                phone.error = "Enter a valid 10 digit number"
            } else {
                phoneNumber = number
                prefs.edit {
                    putString("phone", phoneNumber)
                    putString("language", language)
                }
                showOtp()
            }
        }.withMargins(top = 22), LinearLayout.LayoutParams(-1, dp(54)))
        body.addView(label("By continuing, you agree to our Terms and Privacy Policy.", 12, MUTED, Gravity.CENTER).withMargins(top = 16))
        setContentView(root)
    }

    private fun showOtp() {
        val root = screenContainer("Verify Your Number", "Enter the 6 digit code sent to +91-$phoneNumber", true)
        val body = root.findViewWithTag<LinearLayout>("body")
        val otp = input("OTP", "Try 123456", InputType.TYPE_CLASS_NUMBER)
        otp.gravity = Gravity.CENTER
        otp.textSize = 24f
        body.addView(otp)
        val timer = label("Resend OTP in 00:59", 14, MUTED, Gravity.CENTER).withMargins(top = 12)
        body.addView(timer)
        body.addView(primaryButton("Verify") {
            if (otp.text.toString().trim().length == 6) showRoleSelection() else otp.error = "Enter 6 digits"
        }.withMargins(top = 22), LinearLayout.LayoutParams(-1, dp(54)))
        body.addView(secondaryButton("Change Number") { showLogin() }.withMargins(top = 10), LinearLayout.LayoutParams(-1, dp(48)))
        setContentView(root)
    }

    private fun showRoleSelection() {
        val root = screenContainer("I am a...", "Choose how you will use Madhu-Siri", false)
        val body = root.findViewWithTag<LinearLayout>("body")
        body.addView(roleCard(UserRole.BEEKEEPER, "Beekeeper", "I keep honeybee colonies"))
        body.addView(roleCard(UserRole.FARMER, "Farmer", "I grow crops and use pesticides"))
        body.addView(primaryButton("Continue") {
            prefs.edit { putString("role", selectedRole.name) }
            showProfileSetup()
        }.withMargins(top = 18), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showProfileSetup() {
        val root = screenContainer("Profile Setup", if (selectedRole == UserRole.BEEKEEPER) "Bee keeper details" else "Farm details", true)
        val body = root.findViewWithTag<LinearLayout>("body")
        val nameInput = input("Full Name", "Your name", InputType.TYPE_CLASS_TEXT).also { it.setText(userName) }
        val villageInput = input("Village/Town", "Village or town", InputType.TYPE_CLASS_TEXT).also { it.setText(village) }
        val district = spinner(listOf("Mandya", "Mysuru", "Hassan", "Bengaluru Rural", "Tumakuru"), "Mandya")
        val state = spinner(listOf("Karnataka", "Tamil Nadu", "Kerala", "Andhra Pradesh"), "Karnataka")
        val roleMetric = if (selectedRole == UserRole.BEEKEEPER) {
            input("Number of Hives", "1-100", InputType.TYPE_CLASS_NUMBER)
        } else {
            input("Farm Size", "Acres", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL)
        }
        body.addView(ProfileAvatarView(this), LinearLayout.LayoutParams(dp(112), dp(112)).centered())
        listOf("Full Name" to nameInput, "Village/Town" to villageInput).forEach { (label, edit) ->
            body.addView(fieldLabel(label).withMargins(top = 14))
            body.addView(edit)
        }
        body.addView(fieldLabel("District").withMargins(top = 14))
        body.addView(district, LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(fieldLabel("State").withMargins(top = 14))
        body.addView(state, LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(fieldLabel(if (selectedRole == UserRole.BEEKEEPER) "Number of Hives" else "Farm Size (acres)").withMargins(top = 14))
        body.addView(roleMetric)
        if (selectedRole == UserRole.FARMER) {
            body.addView(chips(listOf("Rice", "Cotton", "Mango", "Vegetables")).withMargins(top = 14))
        }
        body.addView(primaryButton("Save Profile") {
            userName = nameInput.text.toString().ifBlank { "Madhu" }
            village = villageInput.text.toString().ifBlank { "Mandya" }
            prefs.edit {
                putString("name", userName)
                putString("village", village)
                putString("role", selectedRole.name)
                putBoolean("profileSaved", true)
            }
            showDashboard()
        }.withMargins(top = 24), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showDashboard() {
        val root = mainScaffold(if (selectedRole == UserRole.BEEKEEPER) "Beekeeper Dashboard" else "Farmer Dashboard")
        val body = root.findViewWithTag<LinearLayout>("body")
        selectedTab = MainTab.Home

        body.addView(greetingCard())
        if (selectedRole == UserRole.BEEKEEPER) {
            body.addView(alertCard(repo.activeAlert).withMargins(top = 14))
            body.addView(statsRow(listOf("Total Hives" to "12", "Health Alerts" to "2", "Last Log" to "Today")).withMargins(top = 14))
            body.addView(actionGrid(listOf(
                "View Hive Map" to { selectedTab = MainTab.Map; showHiveMap() },
                "Log Health Check" to { selectedTab = MainTab.Health; showHealthLog() }
            )).withMargins(top = 14))
        } else {
            body.addView(sectionTitle("Your Recent Spray Alerts").withMargins(top = 14))
            repo.sprayHistory.take(3).forEach { body.addView(sprayHistoryRow(it).withMargins(top = 8)) }
            body.addView(actionGrid(listOf(
                "I'm Spraying Today" to { showSprayAlert() },
                "View Nearby Hives" to { selectedTab = MainTab.Map; showHiveMap() }
            )).withMargins(top = 14))
            body.addView(tipCarousel().withMargins(top = 14))
        }
        setContentView(root)
    }

    private fun showHiveMap() {
        val root = mainScaffold("Hive Map")
        val body = root.findViewWithTag<LinearLayout>("body")
        selectedTab = MainTab.Map
        body.addView(searchBar("Search hives by name or owner"))
        body.addView(MapPreviewView(this), LinearLayout.LayoutParams(-1, dp(280)))
        body.addView(sectionTitle("Nearby Hives").withMargins(top = 16))
        repo.hives.forEach { hive ->
            body.addView(card {
                addView(title(hive.name, 18, BEE_BLACK, Gravity.START))
                addView(label("${hive.owner} - ${hive.colonies} colonies - ${hive.distanceKm} km away", 14, MUTED, Gravity.START))
                addView(statusBadge(hive.health))
            }.withMargins(top = 8))
        }
        body.addView(primaryButton("Add New Hive") { showAddHive() }.withMargins(top = 18), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showAddHive() {
        val root = screenContainer("Add Hive", "Pin and describe a hive location", true)
        val body = root.findViewWithTag<LinearLayout>("body")
        val name = input("Hive Name", "Hive A-1", InputType.TYPE_CLASS_TEXT)
        val colonies = input("Number of Colonies", "1-20", InputType.TYPE_CLASS_NUMBER)
        val type = spinner(listOf("Wooden", "Clay", "Modern"), "Wooden")
        body.addView(MapPreviewView(this), LinearLayout.LayoutParams(-1, dp(180)))
        body.addView(fieldLabel("Hive Name").withMargins(top = 14)); body.addView(name)
        body.addView(fieldLabel("Number of Colonies").withMargins(top = 14)); body.addView(colonies)
        body.addView(fieldLabel("Hive Type").withMargins(top = 14)); body.addView(type, LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(input("Notes", "Optional notes", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE).withMargins(top = 14))
        body.addView(primaryButton("Save Hive") {
            Toast.makeText(this, "Hive saved locally for demo", Toast.LENGTH_SHORT).show()
            selectedTab = MainTab.Map
            showHiveMap()
        }.withMargins(top = 20), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showSprayAlert() {
        val root = screenContainer("Spray Alert", "Notify beekeepers within 2 km", true)
        val body = root.findViewWithTag<LinearLayout>("body")
        val pesticide = input("Pesticide Name", "e.g. Neem oil", InputType.TYPE_CLASS_TEXT)
        body.addView(MapPreviewView(this), LinearLayout.LayoutParams(-1, dp(190)))
        body.addView(fieldLabel("Crop Type").withMargins(top = 14))
        body.addView(spinner(listOf("Cotton", "Rice", "Mango", "Vegetables"), "Rice"), LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(fieldLabel("Pesticide Name").withMargins(top = 14)); body.addView(pesticide)
        body.addView(statusInfo("Safety Rating", "Caution. Spray at dusk and keep a 2 km buffer.", HONEY_AMBER).withMargins(top = 14))
        body.addView(statusInfo("Affected Beekeepers", "4 beekeepers and 18 hives will be notified.", DANGER).withMargins(top = 10))
        body.addView(input("Additional Notes", "Optional", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE).withMargins(top = 14))
        body.addView(primaryButton("Send Alert Now") {
            Toast.makeText(this, "Spray alert created in demo mode", Toast.LENGTH_LONG).show()
            showDashboard()
        }.withMargins(top = 20), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showHealthLog() {
        val root = mainScaffold("Health Log")
        val body = root.findViewWithTag<LinearLayout>("body")
        selectedTab = MainTab.Health
        body.addView(spinner(repo.hives.map { it.name }, if (repo.hives.isNotEmpty()) repo.hives.first().name else ""), LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(ChartPreviewView(this), LinearLayout.LayoutParams(-1, dp(190)))
        body.addView(sectionTitle("Recent Entries").withMargins(top = 14))
        repo.healthLogs.forEach { log ->
            body.addView(card {
                addView(title(log.hive, 17, BEE_BLACK, Gravity.START))
                addView(label("${log.date} - Strength ${log.strength}/5 - Yield ${log.yieldKg} kg", 14, MUTED, Gravity.START))
                addView(label(log.notes, 13, MUTED, Gravity.START).withMargins(top = 4))
            }.withMargins(top = 8))
        }
        body.addView(primaryButton("Add New Log Entry") { showAddHealthLog() }.withMargins(top = 18), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showAddHealthLog() {
        val root = screenContainer("Add Health Log", "Record hive inspection details", true)
        val body = root.findViewWithTag<LinearLayout>("body")
        val strength = spinner(listOf("5 - Excellent", "4 - Good", "3 - Watch", "2 - Weak", "1 - Critical"), "4 - Good")
        body.addView(fieldLabel("Hive").withMargins(top = 4))
        body.addView(spinner(repo.hives.map { it.name }, if (repo.hives.isNotEmpty()) repo.hives.first().name else ""), LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(fieldLabel("Colony Strength").withMargins(top = 14))
        body.addView(strength, LinearLayout.LayoutParams(-1, dp(52)))
        body.addView(fieldLabel("Queen Status").withMargins(top = 14))
        body.addView(chips(listOf("Present", "Weak", "Missing")))
        body.addView(fieldLabel("Disease Signs").withMargins(top = 14))
        body.addView(checks(listOf("None", "Varroa mites", "Foulbrood", "Other")))
        body.addView(fieldLabel("Honey Yield (kg)").withMargins(top = 14))
        body.addView(input("Honey Yield", "0.0", InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL))
        body.addView(input("Notes", "Inspection notes", InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE).withMargins(top = 14))
        body.addView(primaryButton("Save Log") {
            Toast.makeText(this, "Health log saved offline for sync demo", Toast.LENGTH_LONG).show()
            selectedTab = MainTab.Health
            showHealthLog()
        }.withMargins(top = 20), LinearLayout.LayoutParams(-1, dp(54)))
        setContentView(root)
    }

    private fun showTips() {
        val root = mainScaffold("Bee-Friendly Tips")
        val body = root.findViewWithTag<LinearLayout>("body")
        selectedTab = MainTab.Tips
        body.addView(chips(listOf("Pesticides", "Best Practices", "Ask AI")))
        body.addView(searchBar("Search pesticide safety"))
        repo.pesticides.forEach { pesticide ->
            body.addView(card {
                addView(title(pesticide.name, 18, BEE_BLACK, Gravity.START))
                addView(statusBadge(pesticide.rating))
                addView(label("Spray time: ${pesticide.sprayTime}. Buffer: ${pesticide.bufferZone}.", 14, MUTED, Gravity.START))
            }.withMargins(top = 10))
        }
        body.addView(sectionTitle("Ask AI Chatbot").withMargins(top = 18))
        body.addView(card {
            addView(label("Ask me about pesticide safety, hive protection, and best spray timing.", 14, MUTED, Gravity.START))
            addView(chips(listOf("Is Chlorpyrifos safe?", "Best spray time?", "Protect hives?")).withMargins(top = 10))
        }.withMargins(top = 8))
        setContentView(root)
    }

    private fun showAlertHistory() {
        val root = mainScaffold("Alert History")
        val body = root.findViewWithTag<LinearLayout>("body")
        selectedTab = MainTab.Alerts
        body.addView(chips(listOf("All", "Active", "Acknowledged", "Expired")))
        repo.sprayHistory.forEach {
            body.addView(card {
                addView(title(it.chemical, 18, BEE_BLACK, Gravity.START))
                addView(label("${it.crop} - ${it.date} - ${it.notified} beekeepers notified", 14, MUTED, Gravity.START))
                addView(statusBadge(it.status))
            }.withMargins(top = 10))
        }
        setContentView(root)
    }

    private fun showProfile() {
        val root = mainScaffold("Profile")
        val body = root.findViewWithTag<LinearLayout>("body")
        selectedTab = MainTab.Profile
        body.gravity = Gravity.CENTER_HORIZONTAL
        body.addView(ProfileAvatarView(this), LinearLayout.LayoutParams(dp(112), dp(112)))
        body.addView(title(userName, 24, BEE_BLACK, Gravity.CENTER))
        body.addView(statusBadge(if (selectedRole == UserRole.BEEKEEPER) "Beekeeper" else "Farmer"))
        body.addView(infoCard("Personal Info", listOf(
            "Phone" to "+91-$phoneNumber",
            "Village" to village,
            "District" to "Mandya, Karnataka"
        )).withMargins(top = 18))
        body.addView(infoCard("Settings", listOf(
            "Language" to language,
            "Push Notifications" to "On",
            "SMS Fallback" to "On"
        )).withMargins(top = 12))
        body.addView(notificationToggles().withMargins(top = 12))
        body.addView(secondaryButton("Edit Profile") { showProfileSetup() }.withMargins(top = 16), LinearLayout.LayoutParams(-1, dp(48)))
        body.addView(secondaryButton("Log Out") {
            prefs.edit { clear() }
            phoneNumber = ""
            showLogin()
        }.withMargins(top = 10), LinearLayout.LayoutParams(-1, dp(48)))
        setContentView(root)
    }

    private fun screenContainer(header: String, subtitle: String, back: Boolean): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(BG_PRIMARY)
        }
        val top = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(16))
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(HONEY_GOLD, HIVE_BROWN)
            )
        }
        if (back) top.addView(smallAction("Back") { showDashboard() }, LinearLayout.LayoutParams(dp(96), dp(40)))
        top.addView(title(header, 26, Color.WHITE, Gravity.START))
        top.addView(label(subtitle, 14, Color.WHITE, Gravity.START))
        root.addView(top)

        val scroll = ScrollView(this)
        val body = LinearLayout(this).apply {
            tag = "body"
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(28))
        }
        scroll.addView(body)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return root
    }

    private fun mainScaffold(header: String): LinearLayout {
        val root = screenContainer(header, "Madhu-Siri field companion", false)
        root.addView(bottomNav())
        return root
    }

    private fun bottomNav(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER
        setPadding(dp(4), dp(6), dp(4), dp(8))
        setBackgroundColor(Color.WHITE)
        val tabs = listOf(
            MainTab.Home to "Home",
            MainTab.Map to "Hive Map",
            MainTab.Health to if (selectedRole == UserRole.BEEKEEPER) "Health" else "History",
            MainTab.Tips to "Tips",
            MainTab.Profile to "Profile"
        )
        tabs.forEach { (tab, label) ->
            val view = TextView(context).apply {
                text = label
                gravity = Gravity.CENTER
                textSize = 12f
                setTextColor(if (selectedTab == tab) HIVE_BROWN else MUTED)
                typeface = if (selectedTab == tab) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
                setOnClickListener {
                    when (tab) {
                        MainTab.Home -> showDashboard()
                        MainTab.Map -> showHiveMap()
                        MainTab.Health -> if (selectedRole == UserRole.BEEKEEPER) showHealthLog() else showAlertHistory()
                        MainTab.Tips -> showTips()
                        MainTab.Alerts -> showAlertHistory()
                        MainTab.Profile -> showProfile()
                    }
                }
            }
            addView(view, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
    }

    private fun greetingCard(): View = card {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val text = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        text.addView(title("Hello, $userName!", 22, BEE_BLACK, Gravity.START))
        text.addView(label("Weather: 28 C, 62% humidity. Good bee flying conditions.", 14, MUTED, Gravity.START))
        addView(text, LinearLayout.LayoutParams(0, -2, 1f))
        addView(ProfileAvatarView(context), LinearLayout.LayoutParams(dp(64), dp(64)))
    }

    private fun alertCard(alert: SprayAlert): View = card {
        setCardColor(DANGER)
        addView(title("Spray Alert Nearby", 20, Color.WHITE, Gravity.START))
        addView(label("${alert.farmer} is spraying ${alert.chemical}, ${alert.distanceKm} km away.", 14, Color.WHITE, Gravity.START))
        addView(primaryButton("Mark Hives Closed") {
            Toast.makeText(context, "Alert acknowledged", Toast.LENGTH_SHORT).show()
        }.withMargins(top = 10), LinearLayout.LayoutParams(-1, dp(48)))
    }

    private fun roleCard(role: UserRole, heading: String, description: String): View = card {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val copy = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        copy.addView(title(heading, 20, BEE_BLACK, Gravity.START))
        copy.addView(label(description, 14, MUTED, Gravity.START))
        addView(copy, LinearLayout.LayoutParams(0, -2, 1f))
        addView(RadioButton(context).apply {
            isChecked = selectedRole == role
            setOnClickListener {
                selectedRole = role
                showRoleSelection()
            }
        })
        setOnClickListener {
            selectedRole = role
            showRoleSelection()
        }
    }.withMargins(bottom = 12)

    private fun statsRow(items: List<Pair<String, String>>): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        items.forEach { (name, value) ->
            addView(card {
                gravity = Gravity.CENTER
                addView(title(value, 22, HIVE_BROWN, Gravity.CENTER))
                addView(label(name, 12, MUTED, Gravity.CENTER))
            }, LinearLayout.LayoutParams(0, dp(104), 1f).apply { setMargins(dp(4), 0, dp(4), 0) })
        }
    }

    private fun actionGrid(actions: List<Pair<String, () -> Unit>>): View = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        actions.forEach { (name, action) ->
            addView(primaryButton(name, action), LinearLayout.LayoutParams(0, dp(70), 1f).apply {
                setMargins(dp(4), 0, dp(4), 0)
            })
        }
    }

    private fun sprayHistoryRow(item: SprayHistory): View = card {
        addView(title(item.chemical, 17, BEE_BLACK, Gravity.START))
        addView(label("${item.date} - ${item.crop} - ${item.notified} notified", 14, MUTED, Gravity.START))
    }

    private fun tipCarousel(): View = HorizontalScrollView(this).apply {
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        listOf("Spray at dusk", "Use bee-safe chemicals", "Keep a 2 km buffer").forEach {
            row.addView(card {
                addView(title(it, 16, BEE_BLACK, Gravity.START))
                addView(label("Practical field guidance for safer pollination.", 13, MUTED, Gravity.START))
            }, LinearLayout.LayoutParams(dp(220), dp(112)).apply { rightMargin = dp(10) })
        }
        addView(row)
    }

    private fun infoCard(heading: String, rows: List<Pair<String, String>>): View = card {
        addView(title(heading, 18, BEE_BLACK, Gravity.START))
        rows.forEach { (k, v) ->
            addView(label("$k: $v", 14, MUTED, Gravity.START).withMargins(top = 4))
        }
    }

    private fun notificationToggles(): View = card {
        addView(title("Notification Preferences", 18, BEE_BLACK, Gravity.START))
        listOf("Push Notifications", "SMS Fallback", "Sound", "Vibration").forEach {
            addView(Switch(context).apply {
                text = it
                isChecked = true
                textSize = 14f
                setTextColor(BEE_BLACK)
            })
        }
    }

    private fun statusInfo(label: String, value: String, color: Int): View = card {
        setCardColor(color)
        addView(title(label, 16, Color.WHITE, Gravity.START))
        addView(label(value, 14, Color.WHITE, Gravity.START))
    }

    private fun statusBadge(text: String): View = TextView(this).apply {
        this.text = text
        textSize = 12f
        setTextColor(Color.WHITE)
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(when {
            text.contains("Danger", true) || text.contains("Active", true) || text.contains("Alert", true) -> DANGER
            text.contains("Caution", true) || text.contains("Watch", true) -> HONEY_AMBER
            else -> LEAF_GREEN
        }, dp(18))
        setPadding(dp(10), dp(5), dp(10), dp(5))
    }.withMargins(top = 8)

    private fun card(content: LinearLayout.() -> Unit): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = rounded(Color.WHITE, dp(8), stroke = STROKE)
        content()
    }

    private fun LinearLayout.setCardColor(color: Int) {
        background = rounded(color, dp(8))
    }

    private fun title(text: String, sp: Int, color: Int, gravity: Int): TextView = TextView(this).apply {
        this.text = text
        textSize = sp.toFloat()
        setTextColor(color)
        this.gravity = gravity
        typeface = Typeface.DEFAULT_BOLD
        includeFontPadding = true
    }

    private fun label(text: String, sp: Int, color: Int, gravity: Int): TextView = TextView(this).apply {
        this.text = text
        textSize = sp.toFloat()
        setTextColor(color)
        this.gravity = gravity
        setLineSpacing(2f, 1f)
    }

    private fun sectionTitle(text: String): TextView = title(text, 20, BEE_BLACK, Gravity.START)
    private fun fieldLabel(text: String): TextView = label(text, 13, BEE_BLACK, Gravity.START).apply { typeface = Typeface.DEFAULT_BOLD }

    private fun input(label: String, hint: String, type: Int): EditText = EditText(this).apply {
        this.hint = hint
        inputType = type
        textSize = 16f
        isSingleLine = !hint.contains("notes", true) && type and InputType.TYPE_TEXT_FLAG_MULTI_LINE == 0
        setPadding(dp(14), 0, dp(14), 0)
        background = rounded(Color.WHITE, dp(8), stroke = STROKE)
        contentDescription = label
    }

    private fun spinner(options: List<String>, selected: String): Spinner = Spinner(this).apply {
        adapter = ArrayAdapter(this@MainActivity, android.R.layout.simple_spinner_dropdown_item, options)
        setSelection(options.indexOf(selected).coerceAtLeast(0))
        background = rounded(Color.WHITE, dp(8), stroke = STROKE)
    }

    private fun primaryButton(text: String, click: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(Color.WHITE)
        typeface = Typeface.DEFAULT_BOLD
        background = rounded(HONEY_GOLD, dp(8))
        setOnClickListener { click() }
    }

    private fun secondaryButton(text: String, click: () -> Unit): Button = Button(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(HIVE_BROWN)
        background = rounded(Color.TRANSPARENT, dp(8), stroke = HIVE_BROWN)
        setOnClickListener { click() }
    }

    private fun smallAction(text: String, click: () -> Unit): Button = secondaryButton(text, click).apply {
        minHeight = 0
        minimumHeight = 0
    }

    private fun dots(active: Int): LinearLayout = LinearLayout(this).apply {
        gravity = Gravity.CENTER
        repeat(3) { i ->
            addView(View(context).apply {
                background = rounded(if (i == active) HONEY_GOLD else STROKE, dp(12))
            }, LinearLayout.LayoutParams(if (i == active) dp(28) else dp(10), dp(10)).apply {
                setMargins(dp(4), 0, dp(4), 0)
            })
        }
    }

    private fun chips(items: List<String>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        items.forEach { item ->
            addView(TextView(context).apply {
                text = item
                setTextColor(HIVE_BROWN)
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(dp(12), dp(8), dp(12), dp(8))
                background = rounded(BG_SECONDARY, dp(18), stroke = HONEY_AMBER)
            }, LinearLayout.LayoutParams(-2, -2).apply { rightMargin = dp(8) })
        }
    }

    private fun checks(items: List<String>): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        items.forEach { addView(CheckBox(context).apply { text = it; textSize = 14f; setTextColor(BEE_BLACK) }) }
    }

    private fun searchBar(hint: String): EditText = input("Search", hint, InputType.TYPE_CLASS_TEXT).apply {
        setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_search, 0, 0, 0)
        compoundDrawablePadding = dp(8)
    }.withMargins(bottom = 14)

    private fun rounded(color: Int, radius: Int, stroke: Int? = null): GradientDrawable =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius.toFloat()
            stroke?.let { setStroke(dp(1), it) }
        }

    private fun <T : View> T.withMargins(left: Int = 0, top: Int = 0, right: Int = 0, bottom: Int = 0): T {
        layoutParams = LinearLayout.LayoutParams(-1, -2).apply {
            setMargins(dp(left), dp(top), dp(right), dp(bottom))
        }
        return this
    }

    private fun LinearLayout.LayoutParams.centered(): LinearLayout.LayoutParams = apply {
        gravity = Gravity.CENTER_HORIZONTAL
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private val HONEY_GOLD = Color.rgb(255, 160, 0)
        private val HONEY_AMBER = Color.rgb(255, 143, 0)
        private val HIVE_BROWN = Color.rgb(93, 64, 55)
        private val BEE_BLACK = Color.rgb(33, 33, 33)
        private val LEAF_GREEN = Color.rgb(46, 125, 50)
        private val BG_PRIMARY = Color.rgb(255, 251, 245)
        private val BG_SECONDARY = Color.rgb(255, 248, 225)
        private val MUTED = Color.rgb(96, 87, 82)
        private val STROKE = Color.rgb(236, 224, 210)
        private val DANGER = Color.rgb(211, 47, 47)
    }
}

enum class UserRole { BEEKEEPER, FARMER }
enum class MainTab { Home, Map, Health, Tips, Alerts, Profile }

data class OnboardingSlide(val title: String, val description: String, val kind: String)
data class Hive(val name: String, val owner: String, val colonies: Int, val distanceKm: Double, val health: String)
data class SprayAlert(val farmer: String, val chemical: String, val distanceKm: Double)
data class SprayHistory(val date: String, val crop: String, val chemical: String, val notified: Int, val status: String)
data class HealthLog(val hive: String, val date: String, val strength: Int, val yieldKg: Double, val notes: String)
data class Pesticide(val name: String, val rating: String, val sprayTime: String, val bufferZone: String)

class DemoRepository {
    val activeAlert = SprayAlert("Ravi Gowda", "Lambda-cyhalothrin", 1.4)
    val hives = listOf(
        Hive("Hive A-1", "Madhu", 8, 0.5, "Healthy"),
        Hive("Mango Orchard Hive", "Siri", 5, 1.1, "Watch"),
        Hive("Canal Field Hive", "Basava", 11, 1.8, "Alert")
    )
    val sprayHistory = listOf(
        SprayHistory("Today 6:30 PM", "Rice", "Neem oil", 4, "Active"),
        SprayHistory("Yesterday", "Cotton", "Imidacloprid", 7, "Expired"),
        SprayHistory("May 5", "Mango", "Sulfur spray", 3, "Acknowledged")
    )
    val healthLogs = listOf(
        HealthLog("Hive A-1", "Today", 4, 3.5, "Queen active, brood pattern healthy."),
        HealthLog("Mango Orchard Hive", "Yesterday", 3, 2.0, "Low foraging after rain; recheck in 2 days."),
        HealthLog("Canal Field Hive", "May 5", 2, 0.8, "Mite signs present; treatment advised.")
    )
    val pesticides = listOf(
        Pesticide("Neem oil", "Bee-Safe", "Dusk", "500 m"),
        Pesticide("Sulfur spray", "Use with Caution", "Late evening", "1 km"),
        Pesticide("Imidacloprid", "Dangerous to Bees", "Avoid flowering period", "2 km")
    )
}

class HoneyLogoView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = min(width, height) * 0.38f
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(255, 213, 79)
        canvas.drawPath(hex(cx, cy, r), paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = r * 0.08f
        paint.color = Color.rgb(93, 64, 55)
        canvas.drawPath(hex(cx, cy, r), paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(33, 33, 33)
        canvas.drawOval(cx - r * 0.26f, cy - r * 0.22f, cx + r * 0.26f, cy + r * 0.36f, paint)
        paint.color = Color.WHITE
        paint.alpha = 210
        canvas.drawOval(cx - r * 0.65f, cy - r * 0.4f, cx - r * 0.1f, cy + r * 0.02f, paint)
        canvas.drawOval(cx + r * 0.1f, cy - r * 0.4f, cx + r * 0.65f, cy + r * 0.02f, paint)
        paint.alpha = 255
    }

    private fun hex(cx: Float, cy: Float, r: Float): Path = Path().apply {
        for (i in 0..5) {
            val angle = Math.toRadians((60 * i - 30).toDouble())
            val x = cx + r * cos(angle).toFloat()
            val y = cy + r * sin(angle).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
}

class ProfileAvatarView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val r = (min(width, height) / 2f) * 0.8f
        paint.color = Color.rgb(255, 248, 225)
        canvas.drawCircle(width / 2f, height / 2f, r, paint)
        paint.color = Color.rgb(255, 160, 0)
        canvas.drawCircle(width / 2f, height / 2.5f, r * 0.24f, paint)
        canvas.drawRoundRect(width * 0.24f, height * 0.58f, width * 0.76f, height * 0.9f, r * 0.2f, r * 0.2f, paint)
    }
}

class IllustrationView(context: Context) : View(context) {
    var kind: String = ""
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = Color.rgb(255, 248, 225)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 28f, 28f, paint)
        paint.strokeWidth = 5f
        paint.style = Paint.Style.STROKE
        paint.color = Color.rgb(255, 160, 0)
        val baseY = height * 0.68f
        canvas.drawLine(width * 0.12f, baseY, width * 0.88f, baseY, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color.rgb(93, 64, 55)
        when (kind) {
            "map" -> repeat(3) { i ->
                val x = width * (0.25f + i * 0.25f)
                canvas.drawCircle(x, height * (0.36f + i * 0.08f), 22f, paint)
                paint.style = Paint.Style.STROKE
                paint.color = Color.rgb(255, 160, 0)
                canvas.drawCircle(x, height * (0.36f + i * 0.08f), 56f, paint)
                paint.style = Paint.Style.FILL
                paint.color = Color.rgb(93, 64, 55)
            }
            "handshake" -> {
                canvas.drawRoundRect(width * 0.18f, height * 0.34f, width * 0.52f, height * 0.48f, 24f, 24f, paint)
                canvas.drawRoundRect(width * 0.48f, height * 0.42f, width * 0.82f, height * 0.56f, 24f, 24f, paint)
            }
            else -> {
                canvas.drawRect(width * 0.18f, height * 0.42f, width * 0.38f, baseY, paint)
                canvas.drawRect(width * 0.62f, height * 0.38f, width * 0.82f, baseY, paint)
            }
        }
        paint.style = Paint.Style.FILL
    }
}

class MapPreviewView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = Color.rgb(232, 245, 233)
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 18f, 18f, paint)
        paint.color = Color.rgb(200, 230, 201)
        repeat(5) { i -> canvas.drawRect((i * width / 5f), 0f, (i * width / 5f) + width / 10f, height.toFloat(), paint) }
        paint.color = Color.rgb(25, 118, 210)
        paint.strokeWidth = 8f
        canvas.drawLine(0f, height * 0.7f, width.toFloat(), height * 0.25f, paint)
        paint.style = Paint.Style.FILL
        listOf(0.25f to 0.45f, 0.55f to 0.35f, 0.72f to 0.62f).forEach {
            paint.color = Color.rgb(255, 160, 0)
            canvas.drawCircle(width * it.first, height * it.second, 18f, paint)
            paint.color = Color.rgb(93, 64, 55)
            canvas.drawCircle(width * it.first, height * it.second, 8f, paint)
        }
    }
}

class ChartPreviewView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = Color.WHITE
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), 18f, 18f, paint)
        paint.color = Color.rgb(236, 224, 210)
        paint.strokeWidth = 2f
        repeat(4) { canvas.drawLine(0f, height * (it + 1) / 5f, width.toFloat(), height * (it + 1) / 5f, paint) }
        paint.color = Color.rgb(255, 160, 0)
        paint.strokeWidth = 7f
        val points = listOf(0.1f to 0.72f, 0.3f to 0.52f, 0.5f to 0.62f, 0.7f to 0.36f, 0.9f to 0.28f)
        points.zipWithNext().forEach { (a, b) ->
            canvas.drawLine(width * a.first, height * a.second, width * b.first, height * b.second, paint)
        }
        paint.style = Paint.Style.FILL
        points.forEach { canvas.drawCircle(width * it.first, height * it.second, 9f, paint) }
    }
}
