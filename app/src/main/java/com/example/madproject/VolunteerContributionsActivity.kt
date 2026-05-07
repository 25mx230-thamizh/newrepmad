package com.example.madproject

import android.os.Bundle
import android.util.Log
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.firebase.firestore.ListenerRegistration
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class VolunteerContributionsActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private val repository = FirestoreRepository()
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_volunteer_contributions)

        container = findViewById(R.id.contributions_container)
        
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }

        startListening()
    }

    private fun startListening() {
        listener = repository.getMyContributions { contributions ->
            container.removeAllViews()
            if (contributions.isEmpty()) {
                val tv = TextView(this)
                tv.text = "No contributions yet"
                tv.textAlignment = TextView.TEXT_ALIGNMENT_CENTER
                tv.setPadding(0, 100, 0, 0)
                container.addView(tv)
                return@getMyContributions
            }

            for (contribution in contributions) {
                // Fetch wish details for each contribution
                repository.getWishDetails(contribution.wishId) { wish ->
                    wish?.let { addContributionCard(it, contribution) }
                }
            }
        }
    }

    private fun addContributionCard(wish: Wish, contribution: Contribution) {
        val card = MaterialCardView(this)
        val params = LinearLayout.LayoutParams(-1, -2)
        params.setMargins(0, 0, 0, 32)
        card.layoutParams = params
        card.radius = 48f
        card.cardElevation = 8f

        val layout = LinearLayout(this)
        layout.orientation = LinearLayout.VERTICAL
        layout.setPadding(40, 40, 40, 40)

        // Header: Child Name and Status
        val header = LinearLayout(this)
        header.orientation = LinearLayout.HORIZONTAL
        val nameTv = TextView(this)
        nameTv.text = wish.childName
        nameTv.textSize = 18f
        nameTv.setTypeface(null, android.graphics.Typeface.BOLD)
        val nameParams = LinearLayout.LayoutParams(0, -2, 1f)
        nameTv.layoutParams = nameParams

        val statusTv = TextView(this)
        statusTv.text = wish.status.uppercase()
        statusTv.setTextColor(resources.getColor(R.color.primary_pink, null))
        statusTv.textSize = 12f
        statusTv.setTypeface(null, android.graphics.Typeface.BOLD)

        header.addView(nameTv)
        header.addView(statusTv)

        // Details
        val descTv = TextView(this)
        descTv.text = "${wish.description} (${wish.category})"
        descTv.textSize = 16f
        descTv.setPadding(0, 10, 0, 0)

        val orgTv = TextView(this)
        orgTv.text = "${wish.orphanageName} ✅"
        orgTv.setTextColor(resources.getColor(R.color.success_green, null))
        orgTv.setPadding(0, 10, 0, 0)

        val expiryTv = TextView(this)
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val dateStr = wish.expiryDate?.let { sdf.format(Date(it)) } ?: "N/A"
        expiryTv.text = "Expires: $dateStr"
        expiryTv.textSize = 12f
        expiryTv.setPadding(0, 8, 0, 0)

        // Buttons
        val btnLayout = LinearLayout(this)
        btnLayout.orientation = LinearLayout.HORIZONTAL
        btnLayout.setPadding(0, 20, 0, 0)

        val msgBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle)
        msgBtn.text = "💬 Message"
        msgBtn.isAllCaps = false
        msgBtn.setTextColor(resources.getColor(R.color.primary_blue, null))

        val callBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle)
        callBtn.text = "📞 Call"
        callBtn.isAllCaps = false
        callBtn.setTextColor(resources.getColor(R.color.primary_pink, null))

        btnLayout.addView(msgBtn)
        btnLayout.addView(callBtn)

        layout.addView(header)
        layout.addView(descTv)
        layout.addView(orgTv)
        layout.addView(expiryTv)
        layout.addView(btnLayout)

        card.addView(layout)
        container.addView(card)
    }

    override fun onDestroy() {
        super.onDestroy()
        listener?.remove()
    }
}