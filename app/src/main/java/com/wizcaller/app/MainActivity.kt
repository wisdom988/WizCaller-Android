package com.wizcaller.app

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var numberText: TextView
    private var number = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val perms = arrayOf(
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE,
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.POST_NOTIFICATIONS
        )
        ActivityCompat.requestPermissions(this, perms, 1)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = "WizCaller"
            textSize = 32f
            setTextColor(Color.rgb(0, 120, 80))
            gravity = Gravity.CENTER
        }
        root.addView(title)

        val setDefault = Button(this).apply {
            text = "Set as Default Phone App"
            setOnClickListener {
                val rm = getSystemService(RoleManager::class.java)
                if (rm.isRoleAvailable(RoleManager.ROLE_DIALER) &&
                    !rm.isRoleHeld(RoleManager.ROLE_DIALER)) {
                    startActivityForResult(
                        rm.createRequestRoleIntent(RoleManager.ROLE_DIALER), 2
                    )
                } else {
                    Toast.makeText(this@MainActivity,
                        "Already default or not available", Toast.LENGTH_SHORT).show()
                }
            }
        }
        root.addView(setDefault)

        numberText = TextView(this).apply {
            text = "Enter number"
            textSize = 28f
            gravity = Gravity.CENTER
            setPadding(0, 40, 0, 40)
        }
        root.addView(numberText)

        val keys = listOf(
            listOf("1","2","3"),
            listOf("4","5","6"),
            listOf("7","8","9"),
            listOf("*","0","#")
        )
        for (row in keys) {
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
            }
            for (k in row) {
                val b = Button(this).apply {
                    text = k
                    textSize = 24f
                    layoutParams = LinearLayout.LayoutParams(
                        0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                    )
                    setOnClickListener {
                        number += k
                        numberText.text = number
                    }
                }
                rowLayout.addView(b)
            }
            root.addView(rowLayout)
        }

        val actions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val deleteBtn = Button(this).apply {
            text = "Delete"
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
            setOnClickListener {
                if (number.isNotEmpty()) number = number.dropLast(1)
                numberText.text = if (number.isEmpty()) "Enter number" else number
            }
        }
        val callBtn = Button(this).apply {
            text = "CALL"
            setBackgroundColor(Color.rgb(0, 160, 80))
            setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
            )
            setOnClickListener { makeCall(number) }
        }
        actions.addView(deleteBtn)
        actions.addView(callBtn)
        root.addView(actions)

        val contactsTitle = TextView(this).apply {
            text = "Contacts"
            textSize = 22f
            setPadding(0, 50, 0, 20)
        }
        root.addView(contactsTitle)

        val list = ListView(this)
        root.addView(list)

        val contacts = loadContacts()
        list.adapter = ArrayAdapter(
            this, android.R.layout.simple_list_item_1,
            contacts.map { "${it.first}\n${it.second}" }
        )
        list.setOnItemClickListener { _, _, pos, _ ->
            number = contacts[pos].second
            numberText.text = number
        }

        setContentView(root)
    }

    private fun makeCall(num: String) {
        if (num.isEmpty()) return
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED) {
            startActivity(Intent(Intent.ACTION_CALL, Uri.parse("tel:$num")))
        } else {
            startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$num")))
        }
    }

    private fun loadContacts(): List<Pair<String, String>> {
        val result = mutableListOf<Pair<String, String>>()
        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED) return result

        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )
        cursor?.use {
            while (it.moveToNext() && result.size < 200) {
                result.add(Pair(it.getString(0) ?: "", it.getString(1) ?: ""))
            }
        }
        return result
    }
}
