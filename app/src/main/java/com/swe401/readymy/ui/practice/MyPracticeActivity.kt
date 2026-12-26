package com.swe401.readymy.ui.practice

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.PopupMenu
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.swe401.readymy.R
import com.swe401.readymy.data.local.AppDatabase
import com.swe401.readymy.data.local.Store
import com.swe401.readymy.data.model.DisasterId
import com.swe401.readymy.data.model.PracticeQuestion
import com.swe401.readymy.data.model.QuestionType
import com.swe401.readymy.data.repository.PracticeQuestionRepository
import com.swe401.readymy.databinding.ActivityMyPracticeBinding
import com.swe401.readymy.databinding.ItemPracticeBinding
import com.swe401.readymy.ui.common.BaseActivity
import com.swe401.readymy.ui.common.J3
import com.swe401.readymy.ui.common.J6
import com.swe401.readymy.ui.common.PixelBoxDrawable
import com.swe401.readymy.ui.common.Tab
import com.swe401.readymy.ui.common.bind
import com.swe401.readymy.ui.common.color
import com.swe401.readymy.ui.common.disasterColour
import com.swe401.readymy.ui.common.disasterName
import com.swe401.readymy.ui.common.disasterTile
import com.swe401.readymy.ui.common.dp
import com.swe401.readymy.ui.common.dpi
import com.swe401.readymy.ui.common.fieldStyle
import com.swe401.readymy.ui.common.outline
import com.swe401.readymy.ui.common.pixelBox
import com.swe401.readymy.ui.common.pixelSprite
import com.swe401.readymy.ui.common.pixelText
import com.swe401.readymy.ui.common.secondary
import com.swe401.readymy.ui.common.snack
import com.swe401.readymy.ui.common.tint

/**
 * My practice: the student's own practice questions, read from practice_questions by their user id.
 * Assignment brief, User's page: lists the student's own questions; + opens the editor to add one, and a card
 * opens the question, where EDIT leads to update and delete (see EditPracticeQuestionActivity).
 * The search box and the disaster filter narrow the list; with nothing to show, an empty state says why and how to go on.
 */
class MyPracticeActivity : BaseActivity() {

    private lateinit var b: ActivityMyPracticeBinding
    private lateinit var repo: PracticeQuestionRepository
    private var all: List<PracticeQuestion> = emptyList()
    private var only: DisasterId? = null
    private var highlight = -1L
    private val adapter = PracticeAdapter { open(it) }

    // The editor and the question screen report back what happened ("Question saved", "Question deleted").
    private val openForResult = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@registerForActivityResult
        val data = result.data ?: return@registerForActivityResult
        highlight = data.getLongExtra(EXTRA_ID, -1L)
        load()
        data.getStringExtra(EXTRA_MESSAGE)?.let { snack(it, b.bottomNav.root) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        b = ActivityMyPracticeBinding.inflate(layoutInflater)
        setContentView(b.root)
        repo = PracticeQuestionRepository(AppDatabase.get(this))
        only = savedInstanceState?.getString(KEY_ONLY)?.let(DisasterId::valueOf)

        b.title.pixelText(J6)
        b.add.background = PixelBoxDrawable(color(R.color.primary), color(R.color.ink), dp(2f), dp(8f))
        b.add.setImageResource(R.drawable.ic_add)
        b.add.setPadding(dpi(12), dpi(10), dpi(12), dpi(16))
        b.add.setOnClickListener { openForResult.launch(Intent(this, EditPracticeQuestionActivity::class.java)) }
        // Same 12dp padding as the form fields; without it the outline is drawn shifted and its right and
        // bottom edges are cut off.
        b.search.fieldStyle()
        b.search.doAfterTextChanged { show() }
        b.filter.setOnClickListener { pickFilter() }
        b.showAll.secondary("SHOW ALL")
        b.showAll.setOnClickListener { only = null; b.search.text.clear(); show() }
        b.emptyArt.pixelSprite(R.drawable.pose_reading)
        b.emptyTitle.pixelText(J6)
        b.list.layoutManager = LinearLayoutManager(this)
        b.list.adapter = adapter
        b.bottomNav.bind(this, Tab.PRACTICE)
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        all = repo.readQuestions(Store(this).currentUserId)
        show()
    }

    /** Applies the search text and the disaster filter, then shows the list or the matching empty state. */
    private fun show() {
        val query = b.search.text.toString().trim()
        val shown = all.filter { (only == null || it.disaster == only) && (query.isEmpty() || it.text.contains(query, ignoreCase = true)) }
        styleFilter()
        // Search and filter only make sense once there is something to search.
        b.searchRow.isVisible = all.isNotEmpty()
        adapter.submit(shown, highlight)
        b.list.isVisible = shown.isNotEmpty()
        b.empty.isVisible = shown.isEmpty()
        when {
            all.isEmpty() -> emptyState("No questions yet", "Tap + to write your first one,\nthen practise it before the quiz.", showAll = false)
            only != null && query.isEmpty() -> emptyState("No ${disasterName(only!!)} questions yet", "Write one with +, or show all your questions.", showAll = true)
            shown.isEmpty() -> emptyState("No matching questions", "Try other words, or show all your questions.", showAll = true)
        }
    }

    private fun emptyState(title: String, line: String, showAll: Boolean) {
        b.emptyTitle.text = title
        b.emptyLine.text = line
        b.showAll.isVisible = showAll
    }

    /** ALL ▾ when every disaster is shown; the chosen disaster in yellow when the list is filtered. */
    private fun styleFilter() {
        val d = only
        b.filter.secondary(if (d == null) "ALL ▾" else "${d.name} ▾", J3, if (d == null) R.color.surface else R.color.highlight)
        b.filter.contentDescription = if (d == null) "Showing all disasters. Tap to filter." else "Showing ${disasterName(d)} only. Tap to change."
    }

    private fun pickFilter() {
        val menu = PopupMenu(this, b.filter)
        menu.menu.add(0, 0, 0, "All disasters")
        DisasterId.values().forEachIndexed { i, d -> menu.menu.add(0, i + 1, i + 1, disasterName(d)) }
        menu.setOnMenuItemClickListener { item ->
            only = if (item.itemId == 0) null else DisasterId.values()[item.itemId - 1]
            show(); true
        }
        menu.show()
    }

    private fun open(q: PracticeQuestion) {
        highlight = -1L
        openForResult.launch(Intent(this, PracticeViewActivity::class.java).putExtra(EXTRA_ID, q.id))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        only?.let { outState.putString(KEY_ONLY, it.name) }
    }

    companion object {
        const val EXTRA_ID = "question_id"
        const val EXTRA_MESSAGE = "message"
        private const val KEY_ONLY = "only"
    }
}

/** The tag on a practice card and on the question screen. */
fun typeLabel(t: QuestionType) = when (t) {
    QuestionType.TRUE_FALSE -> "TRUE OR FALSE"
    QuestionType.MULTIPLE_CHOICE -> "4 CHOICES"
    QuestionType.SCENARIO -> "SCENARIO"
}

/** A small white tag with a navy outline (TRUE OR FALSE, YOU, STUDENT). */
fun TextView.tagChip(label: String, fill: Int = R.color.surface, textColour: Int = R.color.ink) {
    text = label
    pixelText(J3, textColour)
    outline(fill)
    setPadding(dpi(6), dpi(3), dpi(6), dpi(2))
}

/** My practice cards. The question just saved gets a yellow ring, as well as the snackbar. */
class PracticeAdapter(private val onTap: (PracticeQuestion) -> Unit) : RecyclerView.Adapter<PracticeAdapter.Holder>() {
    class Holder(val b: ItemPracticeBinding) : RecyclerView.ViewHolder(b.root)

    private var items: List<PracticeQuestion> = emptyList()
    private var ringId = -1L

    fun submit(list: List<PracticeQuestion>, highlightId: Long) {
        items = list
        ringId = highlightId
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemPracticeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(h: Holder, position: Int) {
        val q = items[position]
        val ctx = h.b.root.context
        h.b.card.pixelBox(disasterColour(q.disaster), 2f, 6f, if (q.id == ringId) R.color.highlight else R.color.ink)
        h.b.icon.disasterTile(q.disaster, 52)
        h.b.icon.background = PixelBoxDrawable(ctx.color(R.color.surface), ctx.color(R.color.ink), ctx.dp(2f), ctx.dp(2f))
        h.b.tag.tagChip(typeLabel(q.type))
        h.b.text.text = if (q.type == QuestionType.TRUE_FALSE) "\"${q.text}\"" else q.text
        h.b.root.contentDescription = "${disasterName(q.disaster)}, ${typeLabel(q.type).lowercase()}. ${q.text}"
        h.b.root.setOnClickListener { onTap(q) }
    }
}
