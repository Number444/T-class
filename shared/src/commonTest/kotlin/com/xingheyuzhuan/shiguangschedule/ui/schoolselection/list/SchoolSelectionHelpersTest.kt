package com.xingheyuzhuan.shiguangschedule.ui.schoolselection.list

import com.xingheyuzhuan.shiguangschedule.data.model.RepoType
import com.xingheyuzhuan.shiguangschedule.data.model.RepositoryInfo
import school_index.Adapter
import school_index.AdapterCategory
import school_index.School
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SchoolSelectionHelpersTest {

    private fun makeSchool(
        id: String,
        name: String,
        initial: String,
        categories: List<AdapterCategory>,
    ): School {
        val adapters = categories.mapIndexed { index, cat ->
            Adapter(
                adapter_id = "${id}_$index",
                adapter_name = "$name 适配器 $index",
                category = cat,
                asset_js_path = "${id}_$index.js",
            )
        }
        return School(
            id = id,
            name = name,
            initial = initial,
            resource_folder = id,
            adapters = adapters,
        )
    }

    @Test
    fun hasRegularSchoolAdaptersDistinguishesGeneralToolFromAcademicSchools() {
        val generalOnly = listOf(
            makeSchool("GLOBAL", "通用工具", "T", listOf(AdapterCategory.GENERAL_TOOL))
        )
        assertFalse(SchoolSelectionHelpers.hasRegularSchoolAdapters(emptyList()))
        assertFalse(SchoolSelectionHelpers.hasRegularSchoolAdapters(generalOnly))

        val withBachelor = generalOnly + makeSchool(
            "PKU",
            "北京大学",
            "B",
            listOf(AdapterCategory.BACHELOR_AND_ASSOCIATE),
        )
        assertTrue(SchoolSelectionHelpers.hasRegularSchoolAdapters(withBachelor))

        val withPostgrad = listOf(
            makeSchool("THU", "清华大学", "Q", listOf(AdapterCategory.POSTGRADUATE))
        )
        assertTrue(SchoolSelectionHelpers.hasRegularSchoolAdapters(withPostgrad))
    }

    @Test
    fun filterSchoolsFiltersByCategoryAndTrimmedNameOrInitial() {
        val schools = listOf(
            makeSchool(
                "PKU",
                "北京大学",
                "B",
                listOf(AdapterCategory.BACHELOR_AND_ASSOCIATE, AdapterCategory.POSTGRADUATE),
            ),
            makeSchool(
                "THU",
                "清华大学",
                "Q",
                listOf(AdapterCategory.BACHELOR_AND_ASSOCIATE),
            ),
            makeSchool(
                "TOOL",
                "正方通用教务",
                "Z",
                listOf(AdapterCategory.GENERAL_TOOL),
            ),
        )

        val bachelorAll = SchoolSelectionHelpers.filterSchools(
            schools = schools,
            query = "   ",
            category = AdapterCategory.BACHELOR_AND_ASSOCIATE,
        )
        assertEquals(listOf("PKU", "THU"), bachelorAll.map { it.id })

        val byNameWithSpaces = SchoolSelectionHelpers.filterSchools(
            schools = schools,
            query = " 清华 ",
            category = AdapterCategory.BACHELOR_AND_ASSOCIATE,
        )
        assertEquals(listOf("THU"), byNameWithSpaces.map { it.id })

        val byLowercaseInitial = SchoolSelectionHelpers.filterSchools(
            schools = schools,
            query = "b",
            category = AdapterCategory.POSTGRADUATE,
        )
        assertEquals(listOf("PKU"), byLowercaseInitial.map { it.id })

        val wrongCategory = SchoolSelectionHelpers.filterSchools(
            schools = schools,
            query = "清华",
            category = AdapterCategory.POSTGRADUATE,
        )
        assertTrue(wrongCategory.isEmpty())
    }

    @Test
    fun orderSyncCandidatesPrioritizesItdongThenGiteeThenNonEditableWithoutDuplicates() {
        val github = RepositoryInfo(
            name = "GitHub",
            repoType = RepoType.OFFICIAL,
            url = "https://github.com/example/repo.git",
            branch = "main",
            editable = false,
        )
        val gitee = RepositoryInfo(
            name = "Gitee",
            repoType = RepoType.PUBLIC_FORK,
            url = "https://gitee.com/example/repo.git",
            branch = "main",
            editable = false,
        )
        val itdong = RepositoryInfo(
            name = "ITDONG",
            repoType = RepoType.PUBLIC_FORK,
            url = "https://git.itdong.example/repo.git",
            branch = "main",
            editable = false,
        )
        val custom = RepositoryInfo(
            name = "Custom",
            repoType = RepoType.CUSTOM,
            url = "https://custom.example/repo.git",
            branch = "dev",
            editable = true,
        )

        val ordered = SchoolSelectionHelpers.orderSyncCandidates(listOf(custom, github, gitee, itdong))
        assertEquals(listOf("ITDONG", "Gitee", "GitHub"), ordered.map { it.name })
    }

    @Test
    fun isSyncLogErrorDetectsChineseAndExceptionMessages() {
        assertTrue(SchoolSelectionHelpers.isSyncLogError("拉取失败：连接超时"))
        assertTrue(SchoolSelectionHelpers.isSyncLogError("发生错误：404"))
        assertTrue(SchoolSelectionHelpers.isSyncLogError("java.io.IOException: reset"))
        assertFalse(SchoolSelectionHelpers.isSyncLogError("正在克隆仓库 100%"))
    }
}
