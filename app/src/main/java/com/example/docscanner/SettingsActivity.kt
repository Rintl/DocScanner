package com.example.docscanner.ui.settings

import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.lifecycle.ViewModelProvider
import com.example.docscanner.R
import com.example.docscanner.data.AppPreferences
import com.example.docscanner.databinding.ActivitySettingsBinding
import com.example.docscanner.viewmodel.SettingsViewModel

class SettingsActivity : AppCompatActivity() {
    private lateinit var binding: ActivitySettingsBinding
    private lateinit var viewModel: SettingsViewModel
    private lateinit var preferences: AppPreferences

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySettingsBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Настраиваем ActionBar
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.settings)

        // Инициализируем ViewModel и Preferences
        viewModel = ViewModelProvider(this)[SettingsViewModel::class.java]
        preferences = AppPreferences(this)

        // Загружаем текущие настройки
        loadSettings()

        // Настраиваем обработчики переключателей
        setupListeners()
    }

    private fun loadSettings() {
        // Загружаем все настройки из SharedPreferences
        binding.switchDarkMode.isChecked = preferences.getDarkMode()
        binding.switchAutoDetectDocument.isChecked = preferences.getAutoDetectDocument()
        binding.switchUseFlash.isChecked = preferences.getUseFlash()
        binding.switchHighQualityScan.isChecked = preferences.getHighQualityScan()
        binding.switchUseGrid.isChecked = preferences.getUseGrid()
        binding.switchAutoEnhance.isChecked = preferences.getAutoEnhance()

        // Заполняем список категорий
        viewModel.loadCategories(this)
        viewModel.getCategories().observe(this) { categories ->
            // Здесь мы можем отобразить список категорий или настроить spinner
            // для выбора категории по умолчанию
            val defaultCategory = preferences.getDefaultCategory()
            val categoryNames = categories.map { it.name }
            val adapter = android.widget.ArrayAdapter(
                this,
                android.R.layout.simple_spinner_item,
                categoryNames
            )
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            binding.defaultCategorySpinner.adapter = adapter

            // Выбираем текущую категорию по умолчанию
            val selectedIndex = categoryNames.indexOf(defaultCategory)
            if (selectedIndex != -1) {
                binding.defaultCategorySpinner.setSelection(selectedIndex)
            }
        }
    }

    private fun setupListeners() {
        // Темная тема
        binding.switchDarkMode.setOnCheckedChangeListener { _, isChecked ->
            preferences.setDarkMode(isChecked)
            updateDarkMode(isChecked)
        }

        // Автообнаружение документа
        binding.switchAutoDetectDocument.setOnCheckedChangeListener { _, isChecked ->
            preferences.setAutoDetectDocument(isChecked)
        }

        // Использование вспышки
        binding.switchUseFlash.setOnCheckedChangeListener { _, isChecked ->
            preferences.setUseFlash(isChecked)
        }

        // Высокое качество сканов
        binding.switchHighQualityScan.setOnCheckedChangeListener { _, isChecked ->
            preferences.setHighQualityScan(isChecked)
        }

        // Использование сетки
        binding.switchUseGrid.setOnCheckedChangeListener { _, isChecked ->
            preferences.setUseGrid(isChecked)
        }

        // Автоулучшение изображений
        binding.switchAutoEnhance.setOnCheckedChangeListener { _, isChecked ->
            preferences.setAutoEnhance(isChecked)
        }

        // Выбор категории по умолчанию
        binding.defaultCategorySpinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>?, view: android.view.View?, position: Int, id: Long) {
                val selectedCategory = parent?.getItemAtPosition(position) as String
                preferences.setDefaultCategory(selectedCategory)
            }

            override fun onNothingSelected(parent: android.widget.AdapterView<*>?) {
                // Ничего не делаем
            }
        }

        // Кнопка управления категориями
        binding.manageCategories.setOnClickListener {
            val dialog = CategoriesDialogFragment()
            dialog.show(supportFragmentManager, "CategoriesDialog")
        }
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
}