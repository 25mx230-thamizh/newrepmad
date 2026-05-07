package com.example.madproject

import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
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

class StaffActiveWishesActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private val repository = FirestoreRepository()
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_staff_active_wishes)

        container = findViewById(R.id.active_wishes_container)
        findViewById<TextView>(R.id.back_btn).setOnClickListener { finish() }

        startListening()
    }

    private fun startListening() {
        listener = repository.getStaffActiveWishes { wishes ->
            container.removeAllViews()
            if (wishes.isEmpty()) {
                val tv = TextView(this)
                tv.text = "No active wishes at the moment"
                tv.textAlignment = TextView.TEXT_ALIGNMENT_CENTER
                tv.setPadding(0, 100, 0, 0)
                container.addView(tv)
                return@getStaffActiveWishes
            }

            for (wish in wishes) {
                addActiveWishCard(wish)
            }
        }
    }

    private fun addActiveWishCard(wish: Wish) {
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
        nameTv.setTypeface(null, Typeface.BOLD)
        val nameParams = LinearLayout.LayoutParams(0, -2, 1f)
        nameTv.layoutParams = nameParams

        val statusTv = TextView(this)
        statusTv.text = wish.status.uppercase()
        statusTv.setTextColor(resources.getColor(R.color.primary_blue, null))
        statusTv.textSize = 12f
        statusTv.setTypeface(null, Typeface.BOLD)

        header.addView(nameTv)
        header.addView(statusTv)

        // Description
        val descTv = TextView(this)
        descTv.text = wish.description
        descTv.textSize = 16f
        descTv.setPadding(0, 10, 0, 0)

        val catTv = TextView(this)
        catTv.text = "Category: ${wish.category}"
        catTv.setTextColor(resources.getColor(R.color.primary_pink, null))
        catTv.setPadding(0, 8, 0, 0)

        // Volunteer Info
        val volunteerTv = TextView(this)
        volunteerTv.text = "Volunteer ID: ${wish.assignedVolunteerId ?: "Unknown"}"
        volunteerTv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        volunteerTv.setPadding(0, 12, 0, 0)

        // Expiry
        val expiryTv = TextView(this)
        val sdf = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val dateStr = wish.expiryDate?.let { sdf.format(Date(it)) } ?: "N/A"
        expiryTv.text = "Expiry: $dateStr"
        expiryTv.textSize = 12f
        expiryTv.setPadding(0, 4, 0, 0)

        // Buttons
        val btnLayout = LinearLayout(this)
        btnLayout.orientation = LinearLayout.HORIZONTAL
        btnLayout.setPadding(0, 24, 0, 0)

        val confirmBtn = MaterialButton(this)
        confirmBtn.text = "Mark as Received"
        confirmBtn.isAllCaps = false
        confirmBtn.backgroundTintList = resources.getColorStateList(R.color.primary_pink, null)
        val confirmParams = LinearLayout.LayoutParams(0, -2, 1.2f)
        confirmBtn.layoutParams = confirmParams
        confirmBtn.setOnClickListener {
            wish.wishId?.let { id ->
                repository.markAsReceived(id) { success, message ->
                    if (success) {
                        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Error: $message", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }

        val msgBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle)
        msgBtn.text = "💬"
        msgBtn.layoutParams = LinearLayout.LayoutParams(0, -2, 0.4f)

        val callBtn = MaterialButton(this, null, com.google.android.material.R.attr.borderlessButtonStyle)
        callBtn.text = "📞"
        callBtn.layoutParams = LinearLayout.LayoutParams(0, -2, 0.4f)

        btnLayout.addView(msgBtn)
        btnLayout.addView(callBtn)
        btnLayout.addView(confirmBtn)

        layout.addView(header)
        layout.addView(descTv)
        layout.addView(catTv)
        layout.addView(volunteerTv)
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
