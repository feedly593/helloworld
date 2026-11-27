package com.feedly.helloworld

import android.text.format.DateFormat
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class MessageAdapter(private val items: MutableList<SmsMessageItem> = mutableListOf()) :
    RecyclerView.Adapter<MessageAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val sender: TextView = view.findViewById(R.id.senderText)
        val body: TextView = view.findViewById(R.id.bodyText)
        val timestamp: TextView = view.findViewById(R.id.timestampText)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_message, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = items[position]
        holder.sender.text = item.sender
        holder.body.text = item.body
        holder.timestamp.text = DateFormat.format("dd MMM yyyy, hh:mm a", item.timestampMillis)
    }

    override fun getItemCount(): Int = items.size

    fun replaceAll(newItems: List<SmsMessageItem>) {
        items.clear()
        items.addAll(newItems)
        notifyDataSetChanged()
    }

    fun addOnTop(item: SmsMessageItem) {
        items.add(0, item)
        notifyItemInserted(0)
    }
}
