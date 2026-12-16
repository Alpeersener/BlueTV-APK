package com.bluetv.iptv.data

import android.content.Context
import com.bluetv.iptv.model.CategoryItem
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class CategoryPrefsManager(context: Context) {

    private val prefs = context.getSharedPreferences("bluetv_category_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun saveCategoryStates(categories: List<CategoryItem>, markAsCustomOrder: Boolean = true) {
        val updated = categories.mapIndexed { index, item ->
            item.copy(
                sortOrder = index,
                isCustomOrder = if (markAsCustomOrder) true else item.isCustomOrder
            )
        }
        prefs.edit().putString("saved_categories", gson.toJson(updated)).apply()
    }

    fun resetAllCategories() {
        prefs.edit().remove("saved_categories").apply()
    }

    /**
     * Sunucudan gelen kategorileri varsayılan olarak SUNUCUNUN VERDİĞİ SIRAYA göre döner.
     * Sadece kullanıcı kumanda ile özel sıralama yaptıysa kayıtlı sırayı uygular.
     */
    fun mergeWithSavedStates(
        serverOrderedCategories: List<CategoryItem>,
        includeHidden: Boolean = false,
        useAlphabeticalSort: Boolean = false
    ): List<CategoryItem> {
        if (useAlphabeticalSort) {
            val alpha = serverOrderedCategories.sortedBy { it.categoryName.lowercase() }
            return if (includeHidden) alpha else alpha.filter { it.isVisible }
        }

        val json = prefs.getString("saved_categories", null)
        if (json == null) {
            return if (includeHidden) serverOrderedCategories else serverOrderedCategories.filter { it.isVisible }
        }

        val type = object : TypeToken<List<CategoryItem>>() {}.type
        val savedList: List<CategoryItem> = gson.fromJson(json, type)
            ?: return if (includeHidden) serverOrderedCategories else serverOrderedCategories.filter { it.isVisible }

        val hasCustomOrder = savedList.any { it.isCustomOrder }
        val savedMap = savedList.associateBy { it.categoryId }

        val merged = if (!hasCustomOrder) {
            // Kullanıcı sıralamayı bozmadıysa sunucunun verdiği orijinal sırayı birebir koru
            serverOrderedCategories.mapIndexed { serverIdx, serverCat ->
                val saved = savedMap[serverCat.categoryId]
                serverCat.copy(
                    isVisible = saved?.isVisible ?: true,
                    sortOrder = serverIdx,
                    isCustomOrder = false
                )
            }
        } else {
            serverOrderedCategories.mapIndexed { serverIdx, serverCat ->
                val saved = savedMap[serverCat.categoryId]
                if (saved != null) {
                    serverCat.copy(
                        isVisible = saved.isVisible,
                        sortOrder = saved.sortOrder,
                        isCustomOrder = true
                    )
                } else {
                    serverCat.copy(sortOrder = savedList.size + serverIdx, isCustomOrder = false)
                }
            }.sortedBy { it.sortOrder }
        }

        return if (includeHidden) merged else merged.filter { it.isVisible }
    }
}
