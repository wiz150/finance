package id.prtflio.finance.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import id.prtflio.finance.R
import id.prtflio.finance.data.Transaction

class TransactionAdapter(
  private val onClick: (Transaction) -> Unit
) : RecyclerView.Adapter<TransactionAdapter.VH>() {

  private var items: List<Transaction> = emptyList()

  fun submitList(newItems: List<Transaction>) {
    items = newItems
    notifyDataSetChanged()
  }

  override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH {
    val view = LayoutInflater.from(parent.context)
      .inflate(R.layout.item_transaction, parent, false)
    return VH(view)
  }

  override fun onBindViewHolder(holder: VH, position: Int) {
    holder.bind(items[position], onClick)
  }

  override fun getItemCount(): Int = items.size

  class VH(view: View) : RecyclerView.ViewHolder(view) {
    private val title: TextView = view.findViewById(R.id.txTitle)
    private val sub: TextView = view.findViewById(R.id.txSub)
    private val amount: TextView = view.findViewById(R.id.txAmount)

    fun bind(transaction: Transaction, onClick: (Transaction) -> Unit) {
      title.text = transaction.note.ifBlank { transaction.category }
      val typeLabel = if (transaction.type == "INCOME") "Pemasukan" else "Pengeluaran"
      sub.text = "$typeLabel · ${transaction.category} · ${formatDate(transaction.date)}"
      amount.text = signed(transaction.amount, transaction.type)
      amount.setTextColor(
        if (transaction.type == "INCOME") 0xFF1B5E20.toInt() else 0xB3261E.toInt()
      )
      itemView.setOnClickListener { onClick(transaction) }
    }
  }
}
