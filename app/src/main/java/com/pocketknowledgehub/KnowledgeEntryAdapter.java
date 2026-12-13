
package com.pocketknowledgehub;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class KnowledgeEntryAdapter
        extends RecyclerView.Adapter<KnowledgeEntryAdapter.EntryViewHolder> {

    private List<KnowledgeEntry> entries = new ArrayList<>();

    public void setEntries(List<KnowledgeEntry> newEntries) {
        entries = new ArrayList<>(newEntries);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EntryViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_knowledge_entry, parent, false);

        return new EntryViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull EntryViewHolder holder, int position) {

        KnowledgeEntry entry = entries.get(position);

        holder.title.setText(entry.title);
        holder.category.setText(entry.category);
        holder.summary.setText(entry.summary);

        holder.tags.setText("Tags: " +
                (entry.tags == null || entry.tags.trim().isEmpty()
                        ? "None" : entry.tags));

        holder.reviewCount.setText(
                "Reviewed: " + entry.reviewCount + " times");

        if (entry.isPinned) {
            holder.pinned.setVisibility(View.VISIBLE);
        } else {
            holder.pinned.setVisibility(View.GONE);
        }

        // Open full entry details when tapped
        holder.itemView.setOnClickListener(view -> {
            Intent intent = new Intent(
                    view.getContext(),
                    EntryDetailsActivity.class);

            intent.putExtra("entry_id", entry.id);

            view.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return entries.size();
    }

    static class EntryViewHolder extends RecyclerView.ViewHolder {

        TextView title, category, summary, tags;
        TextView pinned, reviewCount;

        EntryViewHolder(@NonNull View itemView) {
            super(itemView);

            title = itemView.findViewById(R.id.entryItemTitle);
            category = itemView.findViewById(R.id.entryItemCategory);
            summary = itemView.findViewById(R.id.entryItemSummary);
            tags = itemView.findViewById(R.id.entryItemTags);
            pinned = itemView.findViewById(R.id.entryItemPinned);

            reviewCount = itemView.findViewById(
                    R.id.entryItemReviewCount);
        }
    }
}
