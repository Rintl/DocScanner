package com.example.docscanner.ui.settings

import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.example.docscanner.R
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.databinding.ActivitySettingsBinding
import com.example.docscanner.viewmodel.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var viewModel: SettingsViewModel
    private lateinit var preferences: AppPreferences
    private lateinit var sharedPreferences: SharedPreferences
    private lateinit var listener: SharedPreferences.OnSharedPreferenceChangeListener

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Set up ActionBar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings)

        // Initialize ViewModel and Preferences
        viewModel = ViewModelProvider(this)[SettingsViewModel::class.java]
        preferences = AppPreferences(this)
        sharedPreferences = getSharedPreferences(AppPreferences.PREFERENCES_NAME, MODE_PRIVATE)

        // Load current settings
        loadSettings()

        // Set up listeners
        setupListeners()

        // Add preference change listener to update UI when settings change programmatically
        setupPreferenceChangeListener()
    }

    private fun loadSettings() {
        // Load all settings from SharedPreferences
        binding.switchDarkMode.isChecked = preferences.getDarkMode()
        binding.switchAutoDetectDocument.isChecked = preferences.getAutoDetectDocument()
        binding.switchUseFlash.isChecked = preferences.getUseFlash()
        binding.switchHighQualityScan.isChecked = preferences.getHighQualityScan()
        binding.switchUseGrid.isChecked = preferences.getUseGrid()
        binding.switchAutoEnhance.isChecked = preferences.getAutoEnhance()

        // New settings - проверка наличия элементов перед установкой значений
        if (::binding.isInitialized) {
            if (this::binding.isInitialized && binding.switchAutoSave != null) {
                binding.switchAutoSave.isChecked = preferences.getAutoSave()
            }

            if (this::binding.isInitialized && binding.switchAskDocumentName != null) {
                binding.switchAskDocumentName.isChecked = preferences.getAskDocumentName()
            }

            if (this::binding.isInitialized && binding.switchEnableOcr != null) {
                binding.switchEnableOcr.isChecked = preferences.getEnableOcr()
            }

            // Проверка наличия текстового поля версии
            if (this::binding.isInitialized && binding.versionText != null) {
                try {
                    val packageInfo = packageManager.getPackageInfo(packageName, 0)
                    val versionName = packageInfo.versionName
                    binding.versionText.text = getString(R.string.app_version, versionName)
                } catch (e: PackageManager.NameNotFoundException) {
                    binding.versionText.text = getString(R.string.app_version, "1.0.0")
                }
            }
        }

        // Fill categories list
        viewModel.loadCategories(this)
        viewModel.getCategories().observe(this) { categories ->
            // Set up spinner for default category selection
            val defaultCategory = preferences.getDefaultCategory()
            val categoryNames = categories.map { it.name }
            val adapter = android.widget.ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                categoryNames
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.defaultCategorySpinner.adapter = adapter

            // Select current default category
            val selectedIndex = categoryNames.indexOf(defaultCategory)
            if (selectedIndex != -1) {
                binding.defaultCategorySpinner.setSelection(selectedIndex)
            }
        }
    }

    private fun setupPreferenceChangeListener() {
        listener = SharedPreferences.OnSharedPreferenceChangeListener { prefs, key ->
            when (key) {
                AppPreferences.KEY_DARK_MODE -> {
                    binding.switchDarkMode.isChecked = preferences.getDarkMode()
                    updateDarkMode(preferences.getDarkMode())
                }
                AppPreferences.KEY_AUTO_DETECT_DOCUMENT -> {
                    binding.switchAutoDetectDocument.isChecked = preferences.getAutoDetectDocument()
                }
                AppPreferences.KEY_USE_FLASH -> {
                    binding.switchUseFlash.isChecked = preferences.getUseFlash()
                }
                AppPreferences.KEY_HIGH_QUALITY_SCAN -> {
                    binding.switchHighQualityScan.isChecked = preferences.getHighQualityScan()
                }
                AppPreferences.KEY_USE_GRID -> {
                    binding.switchUseGrid.isChecked = preferences.getUseGrid()
                }
                AppPreferences.KEY_AUTO_ENHANCE -> {
                    binding.switchAutoEnhance.isChecked = preferences.getAutoEnhance()
                }

                // Проверка наличия новых элементов перед их использованием
                AppPreferences.KEY_AUTO_SAVE -> {
                    if (this::binding.isInitialized && binding.switchAutoSave != null) {
                        binding.switchAutoSave.isChecked = preferences.getAutoSave()
                    }
                }
                AppPreferences.KEY_ASK_DOCUMENT_NAME -> {
                    if (this::binding.isInitialized && binding.switchAskDocumentName != null) {
                        binding.switchAskDocumentName.isChecked = preferences.getAskDocumentName()
                    }
                }
                AppPreferences.KEY_ENABLE_OCR -> {
                    if (this::binding.isInitialized && binding.switchEnableOcr != null) {
                        binding.switchEnableOcr.isChecked = preferences.getEnableOcr()
                    }
                }
            }
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
    }

    private fun setupListeners() {
        // Dark theme
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            preferences.setDarkMode(isChecked)
            updateDarkMode(isChecked)
        }

        // Auto detect document
        binding.switchAutoDetectDocument.setOnCheckedChangeListener { _, isChecked ->
            preferences.setAutoDetectDocument(isChecked)
        }

        // Use flash
        binding.switchUseFlash.setOnCheckedChangeListener { _, isChecked ->
            preferences.setUseFlash(isChecked)
        }

        // High quality scans
        binding.switchHighQualityScan.setOnCheckedChangeListener { _, isChecked ->
            preferences.setHighQualityScan(isChecked)
        }

        // Use grid
        binding.switchUseGrid.setOnCheckedChangeListener { _, isChecked ->
            preferences.setUseGrid(isChecked)
        }

        // Auto-enhance images
        binding.switchAutoEnhance.setOnCheckedChangeListener { _, isChecked ->
            preferences.setAutoEnhance(isChecked)
        }

        // Проверяем наличие новых элементов перед установкой слушателей
        if (this::binding.isInitialized) {
            // Auto-save
            if (binding.switchAutoSave != null) {
                binding.switchAutoSave.setOnCheckedChangeListener { _, isChecked ->
                    preferences.setAutoSave(isChecked)
                    // If auto-save is enabled, ensure "ask for document name" is disabled
                    if (isChecked && binding.switchAskDocumentName != null) {
                        binding.switchAskDocumentName.isChecked = false
                        preferences.setAskDocumentName(false)
                    }
                }
            }

            // Ask for document name
            if (binding.switchAskDocumentName != null) {
                binding.switchAskDocumentName.setOnCheckedChangeListener { _, isChecked ->
                    preferences.setAskDocumentName(isChecked)
                    // If ask for name is enabled, ensure auto-save is disabled
                    if (isChecked && binding.switchAutoSave != null) {
                        binding.switchAutoSave.isChecked = false
                        preferences.setAutoSave(false)
                    }
                }
            }

            // Enable OCR
            if (binding.switchEnableOcr != null) {
                binding.switchEnableOcr.setOnCheckedChangeListener { _, isChecked ->
                    preferences.setEnableOcr(isChecked)
                }
            }

            // Clear cache
            if (binding.clearCache != null) {
                binding.clearCache.setOnClickListener {
                    showClearCacheDialog()
                }
            }

            // Privacy policy
            if (binding.privacyPolicy != null) {
                binding.privacyPolicy.setOnClickListener {
                    // Open your privacy policy URL
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com/privacy"))
                        startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(this, getString(R.string.unable_to_open_link), Toast.LENGTH_SHORT).show()
                    }
                }
            }

            // Rate app
            if (binding.rateApp != null) {
                binding.rateApp.setOnClickListener {
                    try {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=${packageName}")))
                    } catch (e: Exception) {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=${packageName}")))
                    }
                }
            }

            // Share app
            if (binding.shareApp != null) {
                binding.shareApp.setOnClickListener {
                    val shareIntent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, getString(R.string.share_app_text, "https://play.google.com/store/apps/details?id=${packageName}"))
                        type = "text/plain"
                    }
                    startActivity(Intent.createChooser(shareIntent, getString(R.string.share_app)))
                }
            }
        }

        // Default category selection
        binding.defaultCategorySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val selectedCategory = parent?.getItemAtPosition(position) as String
                preferences.setDefaultCategory(selectedCategory)
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                // Do nothing
            }
        }

        // Categories management
        binding.manageCategories.setOnClickListener {
            val dialog = CategoriesDialogFragment()
            dialog.show(supportFragmentManager, "CategoriesDialog")
        }
    }

    private fun showClearCacheDialog() {
        AlertDialog.Builder(this)
            .setTitle(R.string.clear_cache)
            .setMessage(R.string.clear_cache_confirmation)
            .setPositiveButton(R.string.clear_cache_action) { _, _ ->
                clearAppCache()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun clearAppCache() {
        lifecycleScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    // Clear cache directory
                    deleteDirectory(cacheDir)

                    // Clear external cache if available
                    externalCacheDir?.let { deleteDirectory(it) }
                }

                Toast.makeText(this@SettingsActivity,
                    getString(R.string.cache_cleared), Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(this@SettingsActivity,
                    getString(R.string.error_clearing_cache), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun deleteDirectory(directory: File): Boolean {
        if (directory.exists()) {
            val files = directory.listFiles() ?: return true

            for (file in files) {
                if (file.isDirectory) {
                    deleteDirectory(file)
                } else {
                    file.delete()
                }
            }
        }
        return directory.delete()
    }

    private fun updateDarkMode(darkModeEnabled: Boolean) {
        AppCompatDelegate.setDefaultNightMode(
            if (darkModeEnabled) AppCompatDelegate.MODE_NIGHT_YES
            else AppCompatDelegate.MODE_NIGHT_NO
        )
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            finish()
            return true
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onDestroy() {
        super.onDestroy()
        sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener)
    }
}