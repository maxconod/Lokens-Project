package nz.scuttlebutt.tremolavossbol

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Base64
import android.util.Log
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import androidx.core.content.ContextCompat.checkSelfPermission
import com.google.zxing.integration.android.IntentIntegrator
import org.json.JSONObject

import nz.scuttlebutt.tremolavossbol.tssb.LogTinyEntry
import nz.scuttlebutt.tremolavossbol.utils.Bipf
import nz.scuttlebutt.tremolavossbol.utils.Bipf.Companion.BIPF_LIST
import nz.scuttlebutt.tremolavossbol.utils.Constants.Companion.TINYSSB_APP_IAM
import nz.scuttlebutt.tremolavossbol.utils.Constants.Companion.TINYSSB_APP_TEXTANDVOICE
import nz.scuttlebutt.tremolavossbol.utils.Constants.Companion.TINYSSB_APP_LOKENS
import nz.scuttlebutt.tremolavossbol.utils.Constants.Companion.TINYSSB_APP_KANBAN
import nz.scuttlebutt.tremolavossbol.utils.HelperFunctions.Companion.toBase64
import nz.scuttlebutt.tremolavossbol.utils.HelperFunctions.Companion.toHex
import nz.lokens2023.algorithm_1.Account
import nz.lokens2023.algorithm_1.ackFrom
import nz.lokens2023.algorithm_1.create
import nz.lokens2023.algorithm_5.initialize as initializeLedger
import nz.lokens2023.algorithm_1.initialize as initializeAccount
import nz.lokens2023.algorithm_1.giveTo
import nz.lokens2023.algorithm_5.Ledger
import nz.lokens2023.algorithm_5.add
import nz.lokens2023.algorithm_5.mergeLedgers
import org.json.JSONArray

// pt 3 in https://betterprogramming.pub/5-android-webview-secrets-you-probably-didnt-know-b23f8a8b5a0c

class WebAppInterface(val act: MainActivity, val webView: WebView) {

    var frontend_ready = false

    @JavascriptInterface
    fun onFrontendRequest(s: String) {
        //handle the data captured from webview}
        Log.d("FrontendRequest", s)
        val args = s.split(" ")
        when (args[0]) {
            "onBackPressed" -> {
                (act as MainActivity)._onBackPressed()
            }
            "ready" -> {
                eval("b2f_initialize(\"${act.idStore.identity.toRef()}\")")
                frontend_ready = true
                act.tinyNode.beacon()
            }
            "reset" -> { // UI reset
                // erase DB content
                eval("b2f_initialize(\"${act.idStore.identity.toRef()}\")")
                onFrontendRequest("restream")
            }
            "restream" -> {
                eval("restream = true")
                for (fid in act.tinyRepo.listFeeds()) {
                    Log.d("wai", "restreaming ${fid.toHex()}")
                    var i = 1
                    while (true) {
                        val (payload,mid) = act.tinyRepo.feed_read_content(fid, i)
                        if (payload == null) break
                        Log.d("restream", "${i}, ${payload.size} Bytes")
                        sendToFrontend(fid, i, mid!!, payload)
                        i++
                    }
                }
                eval("restream = false")
            }
            "wipe:others" -> {
                for (fid in act.tinyRepo.listFeeds()) {
                    if (fid == act.idStore.identity.verifyKey)
                        continue
                    act.tinyRepo.delete_feed(fid)
                }
            }
            "qrscan.init" -> {
                val intentIntegrator = IntentIntegrator(act)
                intentIntegrator.setBeepEnabled(false)
                intentIntegrator.setCameraId(0)
                intentIntegrator.setPrompt("SCAN")
                intentIntegrator.setBarcodeImageEnabled(false)
                intentIntegrator.initiateScan()
                return
            }
            "secret:" -> {
                if (importIdentity(args[1])) {
                    /*
                    tremolaState.logDAO.wipe()
                    tremolaState.contactDAO.wipe()
                    tremolaState.pubDAO.wipe()
                    */
                    act.finishAffinity()
                }
                return
            }
            "exportSecret" -> {
                val json = act.idStore.identity.toExportString()!!
                eval("b2f_showSecret('${json}');")
                val clipboard = act.getSystemService(ClipboardManager::class.java)
                val clip = ClipData.newPlainText("simple text", json)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(act, "secret key was also\ncopied to clipboard",
                    Toast.LENGTH_LONG).show()
            }
            "wipe" -> {
                act.settings!!.resetToDefault()
                act.idStore.setNewIdentity(null) // creates new identity
                act.tinyRepo.repo_reset()
                if (act.websocket != null)
                    act.websocket!!.stop()
                if (act.ble != null)
                    act.ble!!.stopBluetooth()
                val ctx = act.applicationContext
                ctx.startActivity(Intent.makeRestartActivityTask(act.applicationContext.packageManager.getLaunchIntentForPackage(ctx.packageName)!!.component))
                Runtime.getRuntime().exit(0)

                // eval("b2f_initialize(\"${tremolaState.idStore.identity.toRef()}\")")
                // FIXME: should kill all active connections, or better then the app
                //act.finishAffinity()
            }
            "add:contact" -> {

                val id = args[1].substring(1,args[1].length-8)
                Log.d("ADD", id)
                act.tinyGoset._add_key(Base64.decode(id, Base64.NO_WRAP))
            }
            /* no alias publishing in tinyTremola
            "add:contact" -> { // ID and alias
                tremolaState.addContact(args[1],
                    Base64.decode(args[2], Base64.NO_WRAP).decodeToString())
                val rawStr = tremolaState.msgTypes.mkFollow(args[1])
                val evnt = tremolaState.msgTypes.jsonToLogEntry(rawStr,
                    rawStr.encodeToByteArray())
                evnt?.let {
                    rx_event(it) // persist it, propagate horizontally and also up
                    tremolaState.peers.newContact(args[1]) // inform online peers via EBT
                }
                    return
            }
            */
            "publ:post" -> { // publ:post tips txt voice
                val a = JSONArray(args[1])
                val tips = ArrayList<String>(0)
                for (i in 0..a.length()-1) {
                    val s = (a[i] as JSONObject).toString()
                    Log.d("publ:post", s)
                    tips.add(s)
                }
                var t: String? = null
                if (args[2] != "null")
                    t = Base64.decode(args[2], Base64.NO_WRAP).decodeToString()
                var v: ByteArray? = null
                if (args.size > 3 && args[3] != "null")
                    v = Base64.decode(args[3], Base64.NO_WRAP)
                public_post_with_voice(tips, t, v)
                return
            }
            "priv:post" -> { // priv:post tips atob(text) atob(voice) rcp1 rcp2 ...
                val a = JSONObject(args[1]) as JSONArray
                val tips = ArrayList<String>(0)
                for (i in 0..a.length()-1) {
                    val s = (a[i] as JSONObject).toString()
                    Log.d("priv;post", s)
                    tips.add(s)
                }
                var t: String? = null
                if (args[2] != "null")
                    t = Base64.decode(args[2], Base64.NO_WRAP).decodeToString()
                var v: ByteArray? = null
                if (args.size > 3 && args[3] != "null")
                    v = Base64.decode(args[3], Base64.NO_WRAP)
                private_post_with_voice(tips, t, v, args.slice(4..args.lastIndex))
                return
            }
            "lokens:send" -> {

                val ledgerJSON = args[1]
                val amount = args[2]
                val recipient = args[3]
                val ledger = jsonToLedger(ledgerJSON); // convert JSON string to Ledger object
                send_lokens(ledger, amount.toLong(), recipient)
                return
            }
            "lokens:createLokens" -> {
                val amount = args[1].toLong()
                val ledger = jsonToLedger(args[2]) // convert JSON string to Ledger object
                create_lokens(amount, ledger)
                return
            }
            "lokens:create" -> {
                val myId = args[1]
                create_ledger(myId)
                return
            }
            "get:media" -> {
                if (checkSelfPermission(act, Manifest.permission.READ_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(act, "No permission to access media files",
                        Toast.LENGTH_SHORT).show()
                    return
                }
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT); // , MediaStore.Images.Media.EXTERNAL_CONTENT_URI)
                intent.type = "image/*"
                act.startActivityForResult(intent, 1001)
            }

            "get:voice" -> { // get:voice
                val intent = Intent(act, RecordActivity::class.java)
                act.startActivityForResult(intent, 808)
                return
            }
            "play:voice" -> { // play:voice b64enc(codec2) from date)
                Log.d("wai", s)
                val voice = Base64.decode(args[1], Base64.NO_WRAP)
                val intent = Intent(act, PlayActivity::class.java)
                intent.putExtra("c2Data", voice)
                if (args.size > 2)
                    intent.putExtra("from", Base64.decode(args[2], Base64.NO_WRAP).decodeToString())
                if (args.size > 3)
                    intent.putExtra("date", Base64.decode(args[3], Base64.NO_WRAP).decodeToString())
                act.startActivity(intent)
                return
            }
            "kanban" -> { // kanban bid atob(prev) atob(operation) atob(arg1) atob(arg2) atob(...)
                /*var bid: String = args[1]
                var prevs: List<String>? = null
                if(args[2] != "null") // prevs == "null" for the first board event (create bord event)
                    prevs = Base64.decode(args[2], Base64.NO_WRAP).decodeToString().split(" ")
                var operation: String = Base64.decode(args[3], Base64.NO_WRAP).decodeToString()
                var argList: List<String>? = null
                if(args[4] != "null")
                    argList = Base64.decode(args[4], Base64.NO_WRAP).decodeToString().split(" ")

                 */
                //var data = JSONObject(Base64.decode(args[1], Base64.NO_WRAP).decodeToString())
                val bid: String? = if (args[1] != "null") args[1] else null
                val prev: List<String>? = if (args[2] != "null") Base64.decode(args[2], Base64.NO_WRAP).decodeToString().split(",").map{ Base64.decode(it, Base64.NO_WRAP).decodeToString()} else null
                val op: String = args[3]
                val argsList: List<String>? = if(args[4] != "null") Base64.decode(args[4], Base64.NO_WRAP).decodeToString().split(",").map{ Base64.decode(it, Base64.NO_WRAP).decodeToString()} else null

                kanban(bid, prev , op, argsList)
            }
            "iam" -> {
                val new_alias = Base64.decode(args[1], Base64.NO_WRAP).decodeToString()
                val lst = Bipf.mkList()
                Bipf.list_append(lst, TINYSSB_APP_IAM)
                Bipf.list_append(lst, Bipf.mkString(new_alias))

                val body = Bipf.encode(lst)
                if (body != null) {
                    act.tinyNode.publish_public_content(body)
                }
            }
            "settings:set" -> {
                when(args[1]) {
                    "ble" -> {act.settings!!.setBleEnabled(args[2].toBooleanStrict())}
                    "udp_multicast" -> {act.settings!!.setUdpMulticastEnabled(args[2].toBooleanStrict())}
                    "websocket" -> {act.settings!!.setWebsocketEnabled(args[2].toBooleanStrict())}
                    "websocket_url" -> {act.settings!!.setWebsocketUrl(args[2])}
                }
            }
            else -> {
                Log.d("onFrontendRequest", "unknown")
            }
        }
    }

    fun eval(js: String) { // send JS string to webkit frontend for execution
        webView.post(Runnable {
            webView.evaluateJavascript(js, null)
        })
    }

    private fun ledgerToJson(ledger: Ledger): String {
        val entries = ledger.idToAccounts.map { (id, account) ->
            "\"$id\": ${accountToJson(account)}"
        }
        return "{ " + entries.joinToString(", ") + " }"
    }

    private fun accountToJson(account: Account): String {
        return "{ \"id\": \"${account.id}\", " +
                "\"createdAmount\": ${account.createdAmount}, " +
                "\"burnedAmount\": ${account.burnedAmount}, " +
                "\"givenTo\": ${mapToJson(account.givenTo)}, " +
                "\"ackFrom\": ${mapToJson(account.ackFrom)} }"
    }

    private fun mapToJson(map: Map<String, Long>): String {
        if (map.isEmpty()) return "{}"
        val entries = map.entries.joinToString(", ") { (key, value) ->
            "\"$key\": $value"
        }
        return "{ $entries }"
    }

    private fun jsonToLedger(json: String): Ledger {
        Log.d("jsonToLedger", "Parsing JSON: $json")
        val ledger = Ledger()
        val jsonObject = JSONObject(json)
        val keys = jsonObject.keys()
        while (keys.hasNext()) {
            val id = keys.next()
            val accountJson = jsonObject.getJSONObject(id)
            val account = Account(
                id = accountJson.getString("id"),
                createdAmount = accountJson.getLong("createdAmount"),
                burnedAmount = accountJson.getLong("burnedAmount"),
                givenTo = jsonToMap(accountJson.getJSONObject("givenTo")),
                ackFrom = jsonToMap(accountJson.getJSONObject("ackFrom"))
            )
            ledger.idToAccounts[id] = account
        }
        return ledger
    }

    fun jsonToMap(jsonObject: JSONObject): MutableMap<String, Long> {
        val map = mutableMapOf<String, Long>()
        val keys = jsonObject.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = jsonObject.getLong(key)
        }
        return map
    }

    fun byteArrayToID(byteArray: ByteArray): String {
        return "@" + Base64.encodeToString(byteArray, Base64.NO_WRAP) + ".ed25519"
    }

    private fun importIdentity(secret: String): Boolean {
        Log.d("D/importIdentity", secret)
        if (act.idStore.setNewIdentity(Base64.decode(secret, Base64.DEFAULT))) {
            // FIXME: remove all decrypted content in the database, try to decode new one
            Toast.makeText(act, "Imported of ID worked. You must restart the app.",
                Toast.LENGTH_SHORT).show()
            return true
        }
        Toast.makeText(act, "Import of new ID failed.", Toast.LENGTH_LONG).show()
        return false
    }

    fun public_post_with_voice(tips: ArrayList<String>, text: String?, voice: ByteArray?) {
        if (text != null)
            Log.d("wai", "post_voice t- ${text}/${text.length}")
        if (voice != null)
            Log.d("wai", "post_voice v- ${voice}/${voice.size}")
        val lst = Bipf.mkList()
        Bipf.list_append(lst, TINYSSB_APP_TEXTANDVOICE)
        // add tips
        Bipf.list_append(lst, if (text == null) Bipf.mkNone() else Bipf.mkString(text))
        Bipf.list_append(lst, if (voice == null) Bipf.mkNone() else Bipf.mkBytes(voice))
        val tst = Bipf.mkInt((System.currentTimeMillis() / 1000).toInt())
        Log.d("wai", "send time is ${tst.getInt()}")
        Bipf.list_append(lst, tst)
        val body = Bipf.encode(lst)
        if (body != null)
            act.tinyNode.publish_public_content(body)
    }

    fun private_post_with_voice(tips: ArrayList<String>, text: String?, voice: ByteArray?, rcps: List<String>) {
        if (text != null)
            Log.d("wai", "post_voice t- ${text}/${text.length}")
        if (voice != null)
            Log.d("wai", "post_voice v- ${voice}/${voice.size}")
        val lst = Bipf.mkList()
        Bipf.list_append(lst, TINYSSB_APP_TEXTANDVOICE)
        // add tips
        Bipf.list_append(lst, if (text == null) Bipf.mkNone() else Bipf.mkString(text))
        Bipf.list_append(lst, if (voice == null) Bipf.mkNone() else Bipf.mkBytes(voice))
        val tst = Bipf.mkInt((System.currentTimeMillis() / 1000).toInt())
        Log.d("wai", "send time is ${tst.getInt()}")
        Bipf.list_append(lst, tst)
        val body = Bipf.encode(lst)
        if (body != null)
            act.tinyNode.publish_public_content(body)
    }

    private fun publish_ledger(ledger: String) {
        val compactLedger = ledger.replace(" ", "")
        Log.d("publish_ledger", "Publishing ledger: $compactLedger")
        eval("b2f_new_lokens_ledger('$compactLedger')")
        val lst = Bipf.mkList()
        Bipf.list_append(lst, TINYSSB_APP_LOKENS)
        Bipf.list_append(lst, Bipf.mkString(compactLedger))
        val body = Bipf.encode(lst)
        if (body != null) {
            act.tinyNode.publish_public_content(body)
        }
    }

    private fun send_lokens(ledger: Ledger, amount: Long, recipient: String) {
        val myId = byteArrayToID(act.idStore.identity.verifyKey)
        if (amount <= 0L) {
            return
        }
        val myAccount = ledger.idToAccounts[myId]
        val updatedMyAccount = giveTo(myAccount!!, amount, recipient)
        var newLedger = add(ledger, updatedMyAccount)

        if(!ledger.idToAccounts.containsKey(recipient)){
            // If recipient does not exist, create a new account for them
            val newAccount = initializeAccount(recipient)
            newLedger = add(newLedger, newAccount)
        }

        val recipientAccount = ackFrom(newLedger.idToAccounts[recipient]!!, newLedger.idToAccounts[myId]!!)
        newLedger = add(newLedger, recipientAccount)

        val newLedgerJSON = ledgerToJson(newLedger)
        publish_ledger(newLedgerJSON)
    }

    private fun create_lokens(amount: Long, ledger: Ledger) {
        val myId = byteArrayToID(act.idStore.identity.verifyKey)
        val myAccount = create(ledger.idToAccounts[myId]!!, amount)
        val newLedger = add(ledger, myAccount)
        val newLedgerJSON = ledgerToJson(newLedger)
        publish_ledger(newLedgerJSON)
    }

    private fun create_ledger(myId: String) {
        var ledger = initializeLedger()
        val account = initializeAccount(myId)
        ledger = add(ledger, account)
        val newLedgerJSON = ledgerToJson(ledger)
        publish_ledger(newLedgerJSON)
    }

    @JavascriptInterface
    fun new_ledger_received(ledgerJSON: String, oldLedgerJSON: String) {
        Log.d("new_ledger_received", "Received new ledger: $ledgerJSON")
        Log.d("new_ledger_received", "Old ledger: $oldLedgerJSON")
        var ledger = jsonToLedger(ledgerJSON)
        if (oldLedgerJSON.isNotEmpty()){
            val oldLedger = jsonToLedger(oldLedgerJSON)
            if(ledger == oldLedger) {
                Log.d("new_ledger_received", "Ledgers are the same, no merge needed.")
                return
            }
            ledger = mergeLedgers(ledger, oldLedger)
        }
        val newLedgerJSON = ledgerToJson(ledger)
        publish_ledger(newLedgerJSON)
    }

    fun kanban(bid: String?, prev: List<String>?, operation: String, args: List<String>?) {
        val lst = Bipf.mkList()
        Bipf.list_append(lst, TINYSSB_APP_KANBAN)
        if (bid != null)
            Bipf.list_append(lst, Bipf.mkBytes(Base64.decode(bid, Base64.NO_WRAP)))
        else
            Bipf.list_append(lst, Bipf.mkNone())

        if(prev != null) {
            val prevList = Bipf.mkList()
            for(p in prev) {
                Bipf.list_append(prevList, Bipf.mkBytes(Base64.decode(p, Base64.NO_WRAP)))
            }
            Bipf.list_append(lst, prevList)
        } else {
            Bipf.list_append(lst, Bipf.mkString("null"))  // TODO: Change to Bipf.mkNone(), but would be incompatible with the old format
        }

        Bipf.list_append(lst, Bipf.mkString(operation))

        if(args != null) {
            for(arg in args) {
                if (Regex("^([A-Za-z0-9+/]{4})*([A-Za-z0-9+/]{3}=|[A-Za-z0-9+/]{2}==)?\$").matches(arg)) {
                    Bipf.list_append(lst, Bipf.mkBytes(Base64.decode(arg, Base64.NO_WRAP)))
                } else { // arg is not a b64 string
                    Bipf.list_append(lst, Bipf.mkString(arg))
                }
            }
        }

        val body = Bipf.encode(lst)

        if (body != null) {
            Log.d("kanban", "published bytes: " + Bipf.decode(body))
            act.tinyNode.publish_public_content(body)
        }
        //val body = Bipf.encode(lst)
        //Log.d("KANBAN BIPF ENCODE", Bipf.bipf_list2JSON(Bipf.decode(body!!)!!).toString())
        //if (body != null)
            //act.tinyNode.publish_public_content(body)

    }

    fun return_voice(voice: ByteArray) {
        var cmd = "b2f_new_voice('" + voice.toBase64() + "');"
        Log.d("CMD", cmd)
        eval(cmd)
    }

    fun sendTinyEventToFrontend(entry: LogTinyEntry) {
        Log.d("wai","sendTinyEvent ${entry.body.toHex()}")
        sendToFrontend(entry.fid, entry.seq, entry.mid, entry.body)
    }

    fun sendToFrontend(fid: ByteArray, seq: Int, mid: ByteArray, payload: ByteArray) {
        Log.d("wai", "sendToFrontend seq=${seq} ${payload.toHex()}")
        val bodyList = Bipf.decode(payload)
        if (bodyList == null || bodyList.typ != BIPF_LIST) {
            Log.d("sendToFrontend", "decoded payload == null")
            return
        }
        val param = Bipf.bipf_list2JSON(bodyList)
        var hdr = JSONObject()
        hdr.put("fid", "@" + fid.toBase64() + ".ed25519")
        hdr.put("ref", mid.toBase64())
        hdr.put("seq", seq)
        var cmd = "b2f_new_event({header:${hdr.toString()},"
        cmd += "public:${param.toString()}"
        cmd += "});"
        Log.d("CMD", cmd)
        eval(cmd)
    }


}
