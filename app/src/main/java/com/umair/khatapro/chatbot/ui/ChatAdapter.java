package com.umair.khatapro.chatbot.ui;

import android.content.Context;
import android.graphics.Typeface;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.umair.khatapro.R;
import com.umair.khatapro.chatbot.model.ActionCard;
import com.umair.khatapro.chatbot.model.ChatMessage;
import com.umair.khatapro.chatbot.model.MetricCard;
import com.umair.khatapro.chatbot.model.SourceChip;
import com.umair.khatapro.util.FormatUtil;
import java.util.ArrayList;
import java.util.List;

public class ChatAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    public interface OnChatActionListener {
        void onSourceChipClick(SourceChip chip);
        void onActionCardClick(ActionCard card);
    }

    private static final int TYPE_USER = 1;
    private static final int TYPE_BOT = 2;

    private final List<ChatMessage> items = new ArrayList<>();
    private final OnChatActionListener listener;

    public ChatAdapter(OnChatActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<ChatMessage> data) {
        items.clear();
        if (data != null) items.addAll(data);
        notifyDataSetChanged();
    }

    public void append(ChatMessage msg) {
        items.add(msg);
        notifyItemInserted(items.size() - 1);
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).isUser() ? TYPE_USER : TYPE_BOT;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inf = LayoutInflater.from(parent.getContext());
        if (viewType == TYPE_USER) {
            return new UserVH(inf.inflate(R.layout.item_chat_user, parent, false));
        }
        return new BotVH(inf.inflate(R.layout.item_chat_bot, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ChatMessage m = items.get(position);
        if (holder instanceof UserVH) {
            UserVH u = (UserVH) holder;
            u.tvMsg.setText(m.text);
            u.tvTime.setText(FormatUtil.dateTime(m.timestamp));
        } else {
            bindBot((BotVH) holder, m);
        }
    }

    private void bindBot(BotVH b, ChatMessage m) {
        Context ctx = b.itemView.getContext();
        b.tvText.setText(m.text);
        b.tvTime.setText(FormatUtil.dateTime(m.timestamp));
        b.tvEngine.setText(m.engineTag != null && !m.engineTag.isEmpty() ? m.engineTag : "Deterministic Ledger");

        if (m.isError) {
            b.tvEngine.setBackgroundResource(R.drawable.bg_pill_red);
            b.tvEngine.setTextColor(ContextCompat.getColor(ctx, R.color.danger_dark));
            b.cardBubble.setStrokeColor(ContextCompat.getColor(ctx, R.color.danger_red));
        } else if (m.isFallback) {
            b.tvEngine.setBackgroundResource(R.drawable.bg_pill_blue);
            b.tvEngine.setTextColor(ContextCompat.getColor(ctx, R.color.info_blue));
            b.cardBubble.setStrokeColor(ContextCompat.getColor(ctx, R.color.border_subtle));
        } else {
            b.tvEngine.setBackgroundResource(R.drawable.bg_pill_green);
            b.tvEngine.setTextColor(ContextCompat.getColor(ctx, R.color.primary_dark));
            b.cardBubble.setStrokeColor(ContextCompat.getColor(ctx, R.color.border_subtle));
        }

        // Grounded Metric Cards
        b.containerMetrics.removeAllViews();
        if (m.metricCards != null && !m.metricCards.isEmpty()) {
            b.containerMetrics.setVisibility(View.VISIBLE);
            for (int i = 0; i < m.metricCards.size(); i++) {
                MetricCard mc = m.metricCards.get(i);
                LinearLayout tile = new LinearLayout(ctx);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
                tile.setBackgroundResource(getToneBg(mc.tone));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (i > 0) lp.setMarginStart(dp(ctx, 6));
                tile.setLayoutParams(lp);

                TextView lbl = new TextView(ctx);
                lbl.setText(mc.label);
                lbl.setTextSize(10.5f);
                lbl.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
                tile.addView(lbl);

                TextView val = new TextView(ctx);
                val.setText(mc.value);
                val.setTextSize(13.5f);
                val.setTypeface(null, Typeface.BOLD);
                val.setTextColor(ContextCompat.getColor(ctx, getToneFg(mc.tone)));
                val.setMaxLines(1);
                tile.addView(val);

                if (mc.subtitle != null && !mc.subtitle.isEmpty()) {
                    TextView sub = new TextView(ctx);
                    sub.setText(mc.subtitle);
                    sub.setTextSize(9.5f);
                    sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                    sub.setMaxLines(1);
                    tile.addView(sub);
                }
                b.containerMetrics.addView(tile);
            }
        } else {
            b.containerMetrics.setVisibility(View.GONE);
        }

        // Grounded Source Chips
        b.containerSources.removeAllViews();
        if (m.sourceChips != null && !m.sourceChips.isEmpty()) {
            b.scrollSources.setVisibility(View.VISIBLE);
            for (int i = 0; i < m.sourceChips.size(); i++) {
                SourceChip chip = m.sourceChips.get(i);
                TextView tv = new TextView(ctx);
                tv.setText(chip.label);
                tv.setTextSize(10.5f);
                tv.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
                tv.setBackgroundResource(R.drawable.bg_rounded_white_border);
                tv.setPadding(dp(ctx, 10), dp(ctx, 5), dp(ctx, 10), dp(ctx, 5));
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                if (i > 0) lp.setMarginStart(dp(ctx, 6));
                tv.setLayoutParams(lp);
                tv.setOnClickListener(v -> {
                    if (listener != null) listener.onSourceChipClick(chip);
                });
                b.containerSources.addView(tv);
            }
        } else {
            b.scrollSources.setVisibility(View.GONE);
        }

        // Human-in-the-loop Action Cards
        b.containerActions.removeAllViews();
        if (m.actionCards != null && !m.actionCards.isEmpty()) {
            b.containerActions.setVisibility(View.VISIBLE);
            for (ActionCard ac : m.actionCards) {
                LinearLayout row = new LinearLayout(ctx);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(android.view.Gravity.CENTER_VERTICAL);
                row.setPadding(dp(ctx, 10), dp(ctx, 8), dp(ctx, 10), dp(ctx, 8));
                row.setBackgroundResource(
                    ActionCard.TYPE_DRAFT_REMINDER.equals(ac.type)
                        ? R.drawable.bg_pill_green : R.drawable.bg_rounded_white_border);
                LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
                rlp.topMargin = dp(ctx, 6);
                row.setLayoutParams(rlp);

                LinearLayout info = new LinearLayout(ctx);
                info.setOrientation(LinearLayout.VERTICAL);
                info.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

                TextView title = new TextView(ctx);
                title.setText(ac.title);
                title.setTextSize(12.5f);
                title.setTypeface(null, Typeface.BOLD);
                title.setTextColor(ContextCompat.getColor(ctx, R.color.text_dark));
                info.addView(title);

                if (ac.subtitle != null && !ac.subtitle.isEmpty()) {
                    TextView sub = new TextView(ctx);
                    sub.setText(ac.subtitle);
                    sub.setTextSize(11f);
                    sub.setTextColor(ContextCompat.getColor(ctx, R.color.text_muted));
                    info.addView(sub);
                }
                row.addView(info);

                MaterialButton btn = new MaterialButton(ctx);
                btn.setText(ac.buttonLabel != null ? ac.buttonLabel : "Open");
                btn.setAllCaps(false);
                btn.setTextSize(11.5f);
                btn.setCornerRadius(dp(ctx, 10));
                btn.setMinimumHeight(0);
                btn.setMinHeight(dp(ctx, 34));
                btn.setInsetTop(0);
                btn.setInsetBottom(0);
                btn.setPadding(dp(ctx, 12), 0, dp(ctx, 12), 0);
                btn.setOnClickListener(v -> {
                    if (listener != null) listener.onActionCardClick(ac);
                });
                row.addView(btn);
                b.containerActions.addView(row);
            }
        } else {
            b.containerActions.setVisibility(View.GONE);
        }
    }

    private int getToneBg(String tone) {
        if (MetricCard.TONE_DANGER.equals(tone)) return R.drawable.bg_squircle_red;
        if (MetricCard.TONE_POSITIVE.equals(tone)) return R.drawable.bg_squircle_green;
        if (MetricCard.TONE_WARNING.equals(tone)) return R.drawable.bg_squircle_amber;
        if (MetricCard.TONE_INFO.equals(tone)) return R.drawable.bg_squircle_blue;
        return R.drawable.bg_rounded_white_border;
    }

    private int getToneFg(String tone) {
        if (MetricCard.TONE_DANGER.equals(tone)) return R.color.danger_dark;
        if (MetricCard.TONE_POSITIVE.equals(tone)) return R.color.income_green;
        if (MetricCard.TONE_WARNING.equals(tone)) return R.color.accent_gold_dark;
        if (MetricCard.TONE_INFO.equals(tone)) return R.color.info_blue;
        return R.color.text_dark;
    }

    private int dp(Context c, int dp) {
        return Math.round(dp * c.getResources().getDisplayMetrics().density);
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class UserVH extends RecyclerView.ViewHolder {
        TextView tvMsg, tvTime;
        UserVH(@NonNull View v) {
            super(v);
            tvMsg = v.findViewById(R.id.tvUserMsg);
            tvTime = v.findViewById(R.id.tvUserTime);
        }
    }

    static class BotVH extends RecyclerView.ViewHolder {
        MaterialCardView cardBubble;
        TextView tvEngine, tvTime, tvText;
        LinearLayout containerMetrics, containerSources, containerActions;
        HorizontalScrollView scrollSources;
        BotVH(@NonNull View v) {
            super(v);
            cardBubble = v.findViewById(R.id.cardBotBubble);
            tvEngine = v.findViewById(R.id.tvBotEngineTag);
            tvTime = v.findViewById(R.id.tvBotTime);
            tvText = v.findViewById(R.id.tvBotText);
            containerMetrics = v.findViewById(R.id.containerMetrics);
            scrollSources = v.findViewById(R.id.scrollSources);
            containerSources = v.findViewById(R.id.containerSources);
            containerActions = v.findViewById(R.id.containerActions);
        }
    }
}
