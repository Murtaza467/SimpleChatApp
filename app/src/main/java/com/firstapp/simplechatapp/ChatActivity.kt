package com.example.simplechat

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.simplechat.databinding.ChatActivityBinding
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ChatActivity : AppCompatActivity() {

    private lateinit var binding: ChatActivityBinding
    private lateinit var firebaseAuth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private lateinit var messageAdapter: MessageAdapter
    private val messageList: MutableList<Message> = mutableListOf()
    private var currentUserId: String = ""
    private var currentUserEmail: String = ""
    private var messagesListener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ChatActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)

        firebaseAuth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val user = firebaseAuth.currentUser
        if (user == null) {
            navigateToLogin()
            return
        }

        currentUserId = user.uid
        currentUserEmail = user.email ?: "User"

        binding.tvChatTitle.text = "Welcome, $currentUserEmail"

        val layoutManager = LinearLayoutManager(this)
        layoutManager.stackFromEnd = true
        binding.rvMessages.layoutManager = layoutManager

        messageAdapter = MessageAdapter(messageList, currentUserId)
        binding.rvMessages.adapter = messageAdapter

        binding.btnSend.setOnClickListener {
            handleSendMessage()
        }

        binding.tvChatTitle.setOnClickListener {
            handleLogout()
        }

        listenForMessages()
    }

    private fun handleSendMessage() {
        val messageText = binding.etMessage.text?.toString()?.trim() ?: ""

        if (messageText.isEmpty()) {
            Toast.makeText(this, "Message cannot be empty.", Toast.LENGTH_SHORT).show()
            return
        }

        if (currentUserId.isEmpty()) {
            Toast.makeText(this, "User not logged in.", Toast.LENGTH_SHORT).show()
            navigateToLogin()
            return
        }

        val timestamp = System.currentTimeMillis()

        val messageData = hashMapOf(
            "message" to messageText,
            "senderId" to currentUserId,
            "timestamp" to timestamp
        )

        firestore.collection("messages")
            .add(messageData)
            .addOnSuccessListener {
                binding.etMessage.setText("")
            }
            .addOnFailureListener {
                Toast.makeText(this, "Failed to send message.", Toast.LENGTH_SHORT).show()
            }
    }

    private fun listenForMessages() {
        messagesListener = firestore.collection("messages")
            .orderBy("timestamp")
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) {
                    return@addSnapshotListener
                }

                messageList.clear()

                for (document in snapshot.documents) {
                    val message = document.toObject(Message::class.java)
                    if (message != null) {
                        messageList.add(message)
                    }
                }

                messageAdapter.notifyDataSetChanged()

                if (messageList.isNotEmpty()) {
                    binding.rvMessages.scrollToPosition(messageList.size - 1)
                }
            }
    }

    private fun handleLogout() {
        firebaseAuth.signOut()
        navigateToLogin()
    }

    private fun navigateToLogin() {
        val intent = Intent(this, MainActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    override fun onDestroy() {
        super.onDestroy()
        messagesListener?.remove()
    }
}
