/*
 * Copyright (C) 2012 Evergreen Open-ILS
 * @author Daniel-Octavian Rizea
 *
 * Copyright (c) 2025 Kenneth H. Cox
 *
 * This program is free software; you can redistribute it and/or
 * modify it under the terms of the GNU General Public License
 * as published by the Free Software Foundation; either version 2
 * of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, see <https://www.gnu.org/licenses/>.
 */
package net.kenstir.ui.view.details

import android.app.AlertDialog
import android.app.Dialog
import android.content.Intent
import android.os.Bundle
import android.text.SpannableString
import android.text.Spanned
import android.text.TextUtils
import android.text.style.URLSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.net.toUri
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import coil3.load
import coil3.request.crossfade
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import net.kenstir.data.model.BibRecord
import net.kenstir.data.service.ImageSize
import net.kenstir.hemlock.R
import net.kenstir.logging.Log
import net.kenstir.ui.App
import net.kenstir.ui.BaseActivity
import net.kenstir.ui.Key
import net.kenstir.ui.util.launchURL
import net.kenstir.ui.util.loadFromUrl
import net.kenstir.ui.util.showAlert
import net.kenstir.ui.view.bookbags.BookBagUtils.showAddToListDialog
import net.kenstir.ui.view.holds.PlaceHoldActivity
import net.kenstir.ui.view.search.CopyInformationActivity
import net.kenstir.ui.view.search.SearchActivity
import net.kenstir.ui.view.search.SearchActivity.Companion.RESULT_CODE_SEARCH_BY_AUTHOR
import net.kenstir.util.expandTemplate
import net.kenstir.util.getCopySummary

class DetailsFragment : Fragment() {
    private var record: BibRecord? = null
    private var orgID: Int = App.svc.consortium.consortiumID
    private var position: Int = 0
    private var total: Int = 0

    private var titleTextView: TextView? = null
    private var formatTextView: TextView? = null
    private var authorTextView: TextView? = null
    private var publisherTextView: TextView? = null
    private var physicalDescriptionTextView: TextView? = null
    private var seriesTextView: TextView? = null
    private var subjectTextView: TextView? = null
    private var synopsisTextView: TextView? = null
    private var isbnTextView: TextView? = null
    private var copySummaryTextView: TextView? = null
    private var subjectTableRow: View? = null
    private var seriesTableRow: View? = null
    private var isbnTableRow: View? = null
    private var placeHoldButton: Button? = null
    private var showCopiesButton: Button? = null
    private var onlineAccessButton: Button? = null
    private var addToBookbagButton: Button? = null
    private var extrasButton: Button? = null
    private var recordImage: ImageView? = null
    private var recordImageLoaded = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            record = savedInstanceState.getSerializable(Key.RECORD_INFO) as BibRecord
            orgID = savedInstanceState.getInt(Key.ORG_ID)
            position = savedInstanceState.getInt(Key.POSITION)
            total = savedInstanceState.getInt(Key.TOTAL)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putSerializable(Key.RECORD_INFO, record)
        outState.putInt(Key.ORG_ID, orgID)
        outState.putInt(Key.POSITION, position)
        outState.putInt(Key.TOTAL, total)
        //activity?.logBundleSize(outState, "DetailsFragment")
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        Log.d(TAG, "${record?.id}: oncreateview")
        val layout = inflater.inflate(
                R.layout.record_details_fragment, container, false) as LinearLayout

        val pagerHeader = layout.findViewById<TextView>(R.id.pager_header_text)
        titleTextView = layout.findViewById(R.id.record_details_title)
        formatTextView = layout.findViewById(R.id.record_details_format)
        authorTextView = layout.findViewById(R.id.record_details_author)
        publisherTextView = layout.findViewById(R.id.record_details_publisher)
        physicalDescriptionTextView = layout.findViewById(R.id.record_details_physical_description)
        seriesTextView = layout.findViewById(R.id.record_details_series_text)
        subjectTextView = layout.findViewById(R.id.record_details_subject_text)
        synopsisTextView = layout.findViewById(R.id.record_details_synopsis_text)
        isbnTextView = layout.findViewById(R.id.record_details_isbn_text)
        recordImage = layout.findViewById(R.id.record_details_image)
        copySummaryTextView = layout.findViewById(R.id.copy_information_summary_text)
        placeHoldButton = layout.findViewById(R.id.place_hold_button)
        showCopiesButton = layout.findViewById(R.id.show_copy_information_button)
        onlineAccessButton = layout.findViewById(R.id.record_details_online_button)
        addToBookbagButton = layout.findViewById(R.id.add_to_bookbag_button)
        extrasButton = layout.findViewById(R.id.extras_button)
        seriesTableRow = layout.findViewById(R.id.record_details_series_row)
        subjectTableRow = layout.findViewById(R.id.record_details_subject_row)
        isbnTableRow = layout.findViewById(R.id.record_details_isbn_row)

        pagerHeader.text = String.format(getString(R.string.record_of), position + 1, total)
        copySummaryTextView?.text = ""
        initButtons()

        // Start async load
        record?.let {
            initImage(it)
            fetchData(it)
        }

        return layout
    }

    private fun initButtons() {
        // disable most buttons until the record is loaded
        placeHoldButton?.isEnabled = false
        showCopiesButton?.isEnabled = false
        onlineAccessButton?.isEnabled = false
        updateButtonViews()
        placeHoldButton?.setOnClickListener {
            val intent = Intent(activity?.applicationContext, PlaceHoldActivity::class.java)
            intent.putExtra(Key.RECORD_INFO, record)
            startActivity(intent)
        }
        showCopiesButton?.setOnClickListener {
            val intent = Intent(activity?.applicationContext, CopyInformationActivity::class.java)
            intent.putExtra(Key.RECORD_INFO, record)
            intent.putExtra(Key.ORG_ID, orgID)
            startActivity(intent)
        }
        onlineAccessButton?.setOnClickListener {
            launchOnlineAccess()
        }
        addToBookbagButton?.setOnClickListener {
            //Analytics.logEvent("lists_addtolist", "via", "details_button")
            (activity as? BaseActivity)?.let {
                record?.let { record ->
                    showAddToListDialog(it, App.account.patronLists, record)
                }
            }
        }
        initExtrasButton()
    }

    private fun initExtrasButton() {
        val extrasLinkText = resources.getString(R.string.app_details_link_text)
        val extrasLinkUrlFormat = resources.getString(R.string.app_details_link_url_template)
        val recordId = record?.id?.toString() ?: ""
        if (extrasLinkText.isEmpty() || extrasLinkUrlFormat.isEmpty() || recordId.isEmpty()) {
            extrasButton?.visibility = View.GONE
        } else {
            // expand template early so that a configuration error can be caught before clicking the button
            extrasButton?.text = extrasLinkText
            val values = mapOf(
                "base_url" to resources.getString(R.string.app_base_url),
                "record_id" to recordId,
            )
            try {
                val url = extrasLinkUrlFormat.expandTemplate(values)
                extrasButton?.setOnClickListener { launchURL(url) }
            } catch (ex: Exception) {
                activity?.showAlert(ex)
                extrasButton?.visibility = View.GONE
            }
        }
    }

    private fun launchURL(url: String) {
        activity?.launchURL(url)
    }

    private fun launchOnlineAccess() {
        val record = this.record ?: return
        val org = App.svc.consortium.findOrg(orgID) ?: return

        val links = App.behavior.getOnlineLocations(record, org.shortname)
        if (links.isEmpty()) return // TODO: alert

        // if there's only one link, launch it without ceremony
        if (links.size == 1 && !resources.getBoolean(R.bool.app_always_popup_online_links)) {
            launchURL(links[0].href)
            return
        }

        // show an alert dialog to choose between links
        val titles = arrayOfNulls<String>(links.size)
        for (i in titles.indices) titles[i] = links[i].text
        val builder = AlertDialog.Builder(activity)
        builder.setTitle(R.string.record_online_access)
        builder.setItems(titles) { _, which -> launchURL(links[which].href) }
        builder.create().show()
    }

    private fun initImage(record: BibRecord) {
        val url = App.svc.biblio.imageUrl(record, ImageSize.MEDIUM)
        recordImage?.loadFromUrl(url) {
            recordImageLoaded = true
        }

        recordImage?.setOnClickListener {
            if (recordImageLoaded) {
                val url = App.svc.biblio.imageUrl(record, ImageSize.LARGE)
                showFullScreenImage(url)
            }
        }
    }

    private fun showFullScreenImage(url: String?) {
        val activity = activity ?: return

        // Instantiate a dialog styled to run full-screen
        val dialog = Dialog(activity, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        dialog.setContentView(R.layout.dialog_full_screen_image)

        // Load the image
        val recordImage = dialog.findViewById<ImageView>(R.id.record_image)
        recordImage.load(url) {
            crossfade(true)
        }

        // Tap to dismiss
        recordImage.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

    private fun updateButtonViews() {
        Log.d(TAG, "${record?.id}: updateButtonViews: title:${record?.title}")

        val record = this.record ?: return

        if (record.isDeleted) {
            placeHoldButton?.isEnabled = false
            showCopiesButton?.isEnabled = false
            onlineAccessButton?.isEnabled = false
            addToBookbagButton?.isEnabled = false
            return
        }

        val org = App.svc.consortium.findOrg(orgID)
        val links = if (org != null) App.behavior.getOnlineLocations(record, org.shortname) else emptyList()
        val numCopies = record.totalCopies(orgID)
        placeHoldButton?.isEnabled = (numCopies > 0)
        showCopiesButton?.isEnabled = (numCopies > 0)
        Log.d(TAG, "${record.id}: updateButtonViews: title:${record.title} links:${links.size} copies:${numCopies}")
        if (links.isEmpty()) {
            onlineAccessButton?.isEnabled = false
            onlineAccessButton?.visibility = View.GONE
        } else {
            onlineAccessButton?.isEnabled = true
            onlineAccessButton?.visibility = View.VISIBLE
        }
    }

    private fun loadFormat() {
        if (!isAdded) return  // discard late results
        formatTextView?.text = record?.iconFormatLabel
    }

    private fun loadMetadata() {
        if (!isAdded) return  // discard late results
        titleTextView?.text = record?.title
        val ss = SpannableString(record?.author)
        ss.setSpan(URLSpan(""), 0, ss.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        authorTextView?.setText(ss, TextView.BufferType.SPANNABLE)
        authorTextView?.setOnClickListener { searchByAuthor() }
        publisherTextView?.text = record?.publishingInfo
        physicalDescriptionTextView?.text = record?.physicalDescription
        synopsisTextView?.text = record?.synopsis
        seriesTextView?.text = record?.series
        seriesTableRow?.visibility = if (TextUtils.isEmpty(record?.series)) View.GONE else View.VISIBLE
        subjectTextView?.text = record?.subject
        subjectTableRow?.visibility = if (TextUtils.isEmpty(record?.subject)) View.GONE else View.VISIBLE
        isbnTextView?.text = record?.isbn
        isbnTableRow?.visibility = if (TextUtils.isEmpty(record?.isbn)) View.GONE else View.VISIBLE
        //updateButtonViews()
    }

    private fun searchByAuthor() {
        val author = record?.author ?: return
        // Instead of setResult and finish, we clear the activity stack and push SearchActivity.
        // A finish would work only from Search Details, not from List Details.
        val intent = Intent(activity, SearchActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        intent.putExtra(Key.SEARCH_TEXT, author)
        intent.putExtra(Key.SEARCH_BY, RESULT_CODE_SEARCH_BY_AUTHOR)
        startActivity(intent)
    }

    private fun loadCopySummary() {
        if (!isAdded) return  // discard late results
        val record = this.record ?: return
        val str = when {
            record.isDeleted ->
                getString(R.string.item_marked_deleted_msg)
            App.behavior.isOnlineResource(record) == true -> {
                val onlineLocation = record.getFirstOnlineLocation()
                if (resources.getBoolean(R.bool.app_show_online_access_hostname) && !onlineLocation.isNullOrEmpty()) {
                    val uri = onlineLocation.toUri()
                    uri.host ?: ""
                } else {
                    ""
                }
            }
            else ->
                record.getCopySummary(resources, orgID)
        }
        copySummaryTextView?.text = str
    }

    private fun fetchData(record: BibRecord) {
        val scope = viewLifecycleOwner.lifecycleScope
        scope.async {
            try {
                Log.d(TAG, "${record.id}: fetchData")
                val start = System.currentTimeMillis()
                val jobs = mutableListOf<Deferred<Any>>()
                val biblioService = App.svc.biblio

                jobs.add(scope.async {
                    val needMARC = resources.getBoolean(R.bool.app_need_marc_record) || resources.getBoolean(R.bool.app_enable_metarecord_holds)
                    biblioService.loadRecordDetails(record, needMARC)
                    loadMetadata()
                    Log.d(TAG, "${record.id}: loadRecordMetadataAsync done")
                })

                jobs.add(scope.async {
                    biblioService.loadRecordAttributes(record)
                    loadFormat()
                    Log.d(TAG, "${record.id}: loadRecordAttributesAsync done")
                })

                jobs.add(scope.async {
                    biblioService.loadRecordCopyCounts(record, orgID)
                    // do not loadCopySummary() yet, we need the MARC loaded
                    Log.d(TAG, "${record.id}: loadRecordCopyCountAsync done")
                })

                jobs.map { it.await() }

                loadCopySummary()
                updateButtonViews()

                Log.logElapsedTime(TAG, start, "${record.id}: fetchData")
            } catch (ex: Exception) {
                activity?.showAlert(ex)
            }
        }
    }

    companion object {
        private const val TAG = "Details"

        fun create(record: BibRecord, orgID: Int, position: Int, total: Int): DetailsFragment {
            Log.d(TAG, "${record.id}: create DetailsFragment")
            val fragment = DetailsFragment()
            fragment.record = record
            fragment.orgID = orgID
            fragment.position = position
            fragment.total = total
            return fragment
        }
    }
}
