package com.wizcaller.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {
    private lateinit var numberText: TextView
    private var number = ""
    private var selectedEmail = ""
    private val allContacts = mutableListOf<String>()
    private val shownContacts = mutableListOf<String>()
    private val emailByPhone = mutableMapOf<String, String>()
    private lateinit var adapter: ArrayAdapter<String>

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ActivityCompat.requestPermissions(this, arrayOf(
            Manifest.permission.READ_CONTACTS, Manifest.permission.READ_CALL_LOG,
            Manifest.permission.CALL_PHONE, Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.POST_NOTIFICATIONS
        ), 1)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 50, 40, 30)
            setBackgroundColor(Color.WHITE)
        }
              val title = TextView(this).apply {
            text = "WizCaller  • FREE"; textSize = 32f; setTextColor(Color.rgb(0,120,255)); gravity = Gravity.START; setTypeface(null, Typeface.BOLD)
              }  
                      root.addView(title)
                val byline = TextView(this).apply {
            text = "by Wisdom Akachukwu Nwite"; textSize = 14f; setTextColor(Color.GRAY); gravity = Gravity.START
        }
        root.addView(byline)
                  root.addView(Button(this).apply {  
            text = "Set as Default Phone App"
            setOnClickListener {
                try {
                    val i = Intent(android.telecom.TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
                    i.putExtra(android.telecom.TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, packageName)
                    startActivity(i)
                } catch (e: Exception) {
                    Toast.makeText(this@MainActivity, "Not supported", Toast.LENGTH_SHORT).show()
                }
            }
        })
        numberText = TextView(this).apply {
            text = "Enter number"; textSize = 28f
            gravity = Gravity.CENTER; setPadding(0,25,0,25)
        }
        root.addView(numberText)

        val keys = listOf("1","2","3","4","5","6","7","8","9","*","0","#")
        for (i in keys.indices step 3) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (j in i until i+3) {
                val key = keys[j]
                row.addView(Button(this).apply {
                    text = key; textSize = 24f
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    setOnClickListener { number += key; selectedEmail=""; numberText.text = number }
                })
            }
            root.addView(row)
        }
        root.addView(Button(this).apply {
            text = "⌫ Delete"; textSize = 20f
            setOnClickListener {
                if (number.isNotEmpty()) {
                    number = number.dropLast(1)
                    numberText.text = if (number.isEmpty()) "Enter number" else number
                }
            }
            setOnLongClickListener { number=""; numberText.text="Enter number"; true }
        })

        fun actionBtn(label: String, color: Int, action: () -> Unit) = Button(this).apply {
            text = label; textSize = 19f
            setBackgroundColor(color); setTextColor(Color.WHITE)
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener { action() }
        }
        val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row1.addView(actionBtn("📞 CALL", Color.rgb(0,160,80)) { makeCall() })
        row1.addView(actionBtn("💬 WhatsApp", Color.rgb(37,180,90)) { openWhatsApp() })
        root.addView(row1)
        val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        row2.addView(actionBtn("✉️ Message", Color.rgb(30,120,220)) { openSms() })
        row2.addView(actionBtn("📧 Email", Color.rgb(220,120,30)) { openEmail() })
        root.addView(row2)

        root.addView(TextView(this).apply {
            text = "Contacts"; textSize = 22f; setPadding(0,35,0,10)
        })
                val searchBox = EditText(this).apply {
            hint = "🔍 Search name or number"; textSize = 18f; setSingleLine(true)
            setBackgroundColor(Color.rgb(240,240,240)); setPadding(35,30,35,30)
        }
        root.addView(searchBox)

        val list = ListView(this)
        list.layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, shownContacts)
        list.adapter = adapter
        list.setOnItemClickListener { _,_,pos,_ ->
            number = shownContacts[pos].substringAfterLast("\n").trim()
            selectedEmail = emailByPhone[clean(number)] ?: ""
            numberText.text = number
        }
        root.addView(list)

        searchBox.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                val q = s.toString().trim().lowercase()
                shownContacts.clear()
                shownContacts.addAll(if (q.isEmpty()) allContacts else allContacts.filter { it.lowercase().contains(q) })
                adapter.notifyDataSetChanged()
            }
            override fun beforeTextChanged(s: CharSequence?,a:Int,b:Int,c:Int) {}
            override fun onTextChanged(s: CharSequence?,a:Int,b:Int,c:Int) {}
        })
        setContentView(root)
        loadContacts()
    }

    override fun onRequestPermissionsResult(r:Int,p:Array<out String>,g:IntArray) {
        super.onRequestPermissionsResult(r,p,g); loadContacts()
    }
    private fun clean(n:String) = n.filter { it.isDigit() || it=='+' }
    private fun needNumber(): Boolean {
        if (number.isEmpty()) Toast.makeText(this,"Tap a contact or enter number first",Toast.LENGTH_SHORT).show()
        return number.isNotEmpty()
    }
    private fun makeCall() {
        if (!needNumber()) return
        val uri = Uri.parse("tel:$number")
        if (ContextCompat.checkSelfPermission(this,Manifest.permission.CALL_PHONE)==PackageManager.PERMISSION_GRANTED)
            startActivity(Intent(Intent.ACTION_CALL,uri))
        else startActivity(Intent(Intent.ACTION_DIAL,uri))
    }
    private fun openWhatsApp() {
        if (!needNumber()) return
        var n = clean(number).removePrefix("+")
        if (n.startsWith("0")) n = "234" + n.drop(1)
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$n"))) }
        catch (e:Exception) { Toast.makeText(this,"WhatsApp not found",Toast.LENGTH_SHORT).show() }
    }
    private fun openSms() {
        if (!needNumber()) return
        startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$number")))
    }
    private fun openEmail() {
        val i = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$selectedEmail"))
        try { startActivity(i) }
        catch (e:Exception) { Toast.makeText(this,"No email app found",Toast.LENGTH_SHORT).show() }
    }
    private fun loadContacts() {
        if (ContextCompat.checkSelfPermission(this,Manifest.permission.READ_CONTACTS)!=PackageManager.PERMISSION_GRANTED) return
        emailByPhone.clear()
        contentResolver.query(ContactsContract.CommonDataKinds.Email.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Email.ADDRESS, ContactsContract.CommonDataKinds.Email.CONTACT_ID),
            null,null,null)?.use { c ->
            while (c.moveToNext()) {
                val email = c.getString(0) ?: continue
                // store by contact id temporarily, matched below by name lookup is skipped
                emailByPhone["id:"+c.getString(1)] = email
            }
        }
        allContacts.clear()
        contentResolver.query(ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER,
                    ContactsContract.CommonDataKinds.Phone.CONTACT_ID),
            null,null,ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME+" ASC")?.use { c ->
            while (c.moveToNext()) {
                val name=c.getString(0)?:continue; val phone=c.getString(1)?:continue
                allContacts.add("$name\n$phone")
                emailByPhone["id:"+c.getString(2)]?.let { emailByPhone[clean(phone)] = it }
            }
        }
        shownContacts.clear(); shownContacts.addAll(allContacts)
        if (::adapter.isInitialized) adapter.notifyDataSetChanged()
    }
}
