package com.example.docscanner.ui.settings

import android.app.Dialog
import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.docscanner.R
import com.example.docscanner.data.Category
import com.example.docscanner.viewmodel.SettingsViewModel
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import kotlinx.coroutines.launch
import top.defaults.colorpicker.ColorPickerPopup

class CategoriesDialogFragment : BottomSheetDialogFragment() {

    private lateinit var viewModel: SettingsViewModel
    private lateinit var adapter: CategoryAdapter
    private var selectedColor = "#607D8B" // Blue Grey default

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_categories_dialog, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        viewModel = ViewModelProvider(requireActivity())[SettingsViewModel::class.java]

        // Настраиваем RecyclerView
        val recyclerView = view.findViewById<RecyclerView>(R.id.recyclerViewCategories)
        adapter = CategoryAdapter(
            onEdit = { category -> showEditCategoryDialog(category) },
            onDelete = { category -> showDeleteCategoryDialog(category) }
        )
        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter

        // Наблюдаем за изменениями списка категорий
        viewModel.getCategories().observe(viewLifecycleOwner) { categories ->
            adapter.submitList(categories)

            // Показываем/скрываем сообщение о пустом списке
            val emptyView = view.findViewById<TextView>(R.id.emptyView)
            if (categories.isEmpty()) {
                emptyView.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
            } else {
                emptyView.visibility = View.GONE
                recyclerView.visibility = View.VISIBLE
            }
        }

        // Кнопка добавления категории
        view.findViewById<Button>(R.id.buttonAddCategory).setOnClickListener {
            showAddCategoryDialog()
        }

        // Если список категорий пуст, загружаем его
        if (viewModel.getCategories().value?.isEmpty() == true) {
            viewModel.loadCategories(requireContext())
        }
    }

    private fun showAddCategoryDialog() {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_edit_category, null)

        val colorPreview = dialogView.findViewById<View>(R.id.colorPreview)
        colorPreview.setBackgroundColor(Color.parseColor(selectedColor))

        colorPreview.setOnClickListener {
            showColorPicker(selectedColor) { color ->
                selectedColor = String.format("#%06X", 0xFFFFFF and color)
                colorPreview.setBackgroundColor(color)
            }
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.add_category)
            .setView(dialogView)
            .setPositiveButton(R.string.add, null) // Устанавливаем слушатель ниже
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(Dialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val nameEditText = dialogView.findViewById<EditText>(R.id.editTextCategoryName)
                val name = nameEditText.text.toString().trim()

                if (name.isEmpty()) {
                    nameEditText.error = getString(R.string.name_cannot_be_empty)
                    return@setOnClickListener
                }

                // Добавляем новую категорию
                viewModel.addCategory(requireContext(), name, selectedColor) { success ->
                    lifecycleScope.launch {
                        if (success) {
                            dialog.dismiss()
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.category_added_successfully),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.error_adding_category),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }

        dialog.show()
    }

    private fun showEditCategoryDialog(category: Category) {
        val dialogView = LayoutInflater.from(requireContext())
            .inflate(R.layout.dialog_add_edit_category, null)

        val nameEditText = dialogView.findViewById<EditText>(R.id.editTextCategoryName)
        nameEditText.setText(category.name)

        selectedColor = category.color
        val colorPreview = dialogView.findViewById<View>(R.id.colorPreview)
        colorPreview.setBackgroundColor(Color.parseColor(selectedColor))

        colorPreview.setOnClickListener {
            showColorPicker(selectedColor) { color ->
                selectedColor = String.format("#%06X", 0xFFFFFF and color)
                colorPreview.setBackgroundColor(color)
            }
        }

        val dialog = MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.edit_category)
            .setView(dialogView)
            .setPositiveButton(R.string.save, null) // Устанавливаем слушатель ниже
            .setNegativeButton(R.string.cancel, null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(Dialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val name = nameEditText.text.toString().trim()

                if (name.isEmpty()) {
                    nameEditText.error = getString(R.string.name_cannot_be_empty)
                    return@setOnClickListener
                }

                // Обновляем категорию
                viewModel.updateCategory(requireContext(), category.id, name, selectedColor) { success ->
                    lifecycleScope.launch {
                        if (success) {
                            dialog.dismiss()
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.category_updated_successfully),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.error_updating_category),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }

        dialog.show()
    }

    private fun showDeleteCategoryDialog(category: Category) {
        // Не даем удалить стандартные категории
        if (category.id <= 5) { // Первые 5 категорий считаем стандартными
            Toast.makeText(
                requireContext(),
                getString(R.string.cannot_delete_default_category),
                Toast.LENGTH_SHORT
            ).show()
            return
        }

        MaterialAlertDialogBuilder(requireContext())
            .setTitle(R.string.delete_category)
            .setMessage(getString(R.string.delete_category_confirmation, category.name))
            .setPositiveButton(R.string.delete) { _, _ ->
                viewModel.deleteCategory(requireContext(), category.id) { success ->
                    lifecycleScope.launch {
                        if (success) {
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.category_deleted_successfully),
                                Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            Toast.makeText(
                                requireContext(),
                                getString(R.string.error_deleting_category),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showColorPicker(initialColor: String, onColorSelected: (Int) -> Unit) {
        val initialColorInt = try {
            Color.parseColor(initialColor)
        } catch (e: Exception) {
            ContextCompat.getColor(requireContext(), R.color.purple_500)
        }

        ColorPickerPopup.Builder(requireContext())
            .initialColor(initialColorInt)
            .enableBrightness(true)
            .enableAlpha(false)
            .okTitle(getString(R.string.choose))
            .cancelTitle(getString(R.string.cancel))
            .showIndicator(true)
            .showValue(false)
            .build()
            .show(object : ColorPickerPopup.ColorPickerObserver() {
                override fun onColorPicked(color: Int) {
                    onColorSelected(color)
                }
            })
    }

    inner class CategoryAdapter(
        private val onEdit: (Category) -> Unit,
        private val onDelete: (Category) -> Unit
    ) : RecyclerView.Adapter<CategoryAdapter.CategoryViewHolder>() {

        private var categories: List<Category> = emptyList()

        fun submitList(newList: List<Category>) {
            categories = newList
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CategoryViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_category, parent, false)
            return CategoryViewHolder(view)
        }

        override fun onBindViewHolder(holder: CategoryViewHolder, position: Int) {
            holder.bind(categories[position])
        }

        override fun getItemCount(): Int = categories.size

        inner class CategoryViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val colorView = itemView.findViewById<View>(R.id.categoryColor)
            private val nameTextView = itemView.findViewById<TextView>(R.id.categoryName)
            private val editButton = itemView.findViewById<ImageButton>(R.id.editButton)
            private val deleteButton = itemView.findViewById<ImageButton>(R.id.deleteButton)

            fun bind(category: Category) {
                nameTextView.text = category.name
                try {
                    colorView.setBackgroundColor(Color.parseColor(category.color))
                } catch (e: Exception) {
                    colorView.setBackgroundColor(ContextCompat.getColor(requireContext(), R.color.purple_500))
                }

                // Для стандартных категорий (id <= 5) отключаем кнопку удаления
                deleteButton.isEnabled = category.id > 5

                editButton.setOnClickListener { onEdit(category) }
                deleteButton.setOnClickListener { onDelete(category) }
            }
        }
    }
}