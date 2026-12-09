package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FluxGramConfig;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.HeaderCell;
import org.telegram.ui.Cells.ShadowSectionCell;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;

public class FluxGramSettingsActivity extends BaseFragment {

    private static final int ID_HIDE_TYPING = 1;
    private static final int ID_KEEP_OFFLINE = 2;
    private static final int ID_SHOW_IDS = 3;
    private static final int ID_BUBBLE_RADIUS = 4;
    private static final int ID_FONT_SIZE = 5;

    private static final int TYPE_HEADER = 0;
    private static final int TYPE_CHECK = 1;
    private static final int TYPE_VALUE = 2;
    private static final int TYPE_SHADOW = 3;

    private RecyclerListView listView;
    private LinearLayoutManager layoutManager;
    private ListAdapter adapter;

    private final ArrayList<Item> items = new ArrayList<>();

    private static class Item {
        final int type;
        final int id;
        final CharSequence text;
        CharSequence value;
        boolean checked;
        int option = -1;

        Item(int type, int id, CharSequence text) {
            this.type = type;
            this.id = id;
            this.text = text;
        }
    }

    @Override
    protected boolean useSimpleActionBar() {
        return true;
    }

    @Override
    public View createView(Context context) {
        setHasOwnBackground(true);

        simpleActionBar.setBackButtonImage(R.drawable.ic_ab_back);
        simpleActionBar.setTitle(LocaleController.getString(R.string.FluxGramSettings));
        simpleActionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });
        if (parentLayout != null && parentLayout.isRightLayout()) {
            simpleActionBar.setBackButtonImage(R.drawable.ic_ab_close);
        }

        buildItems();

        FrameLayout contentView = new FrameLayout(context);

        listView = new RecyclerListView(context);
        listView.setLayoutManager(layoutManager = new LinearLayoutManager(context));
        listView.setAdapter(adapter = new ListAdapter(context));
        listView.setVerticalScrollBarEnabled(false);
        listView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        contentView.addView(listView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        listView.setOnItemClickListener((view, position) -> {
            if (position < 0 || position >= items.size()) {
                return;
            }
            final Item item = items.get(position);
            if (item.option >= 0) {
                item.checked = !item.checked;
                FluxGramConfig.setMenuOptionHidden(item.option, item.checked);
                ((TextCheckCell) view).setChecked(item.checked);
                return;
            }
            switch (item.id) {
                case ID_HIDE_TYPING:
                    item.checked = !item.checked;
                    FluxGramConfig.setHideTyping(item.checked);
                    ((TextCheckCell) view).setChecked(item.checked);
                    break;
                case ID_KEEP_OFFLINE:
                    item.checked = !item.checked;
                    FluxGramConfig.setKeepOffline(item.checked);
                    ((TextCheckCell) view).setChecked(item.checked);
                    break;
                case ID_SHOW_IDS:
                    item.checked = !item.checked;
                    FluxGramConfig.setShowIds(item.checked);
                    ((TextCheckCell) view).setChecked(item.checked);
                    break;
                case ID_BUBBLE_RADIUS: {
                    int radius = SharedConfig.bubbleRadius + 2;
                    if (radius > 20) {
                        radius = 2;
                    }
                    applyBubbleRadius(radius);
                    item.value = radius + " dp";
                    adapter.notifyItemChanged(position);
                    break;
                }
                case ID_FONT_SIZE: {
                    int size = SharedConfig.fontSize + 1;
                    if (size > 24) {
                        size = 12;
                    }
                    applyFontSize(size);
                    item.value = String.valueOf(size);
                    adapter.notifyItemChanged(position);
                    break;
                }
            }
        });

        fragmentView = contentView;
        return fragmentView;
    }

    private void buildItems() {
        items.clear();

        items.add(header(R.string.FluxGramAppearance));
        items.add(value(ID_BUBBLE_RADIUS, R.string.FluxGramBubbleRadius, SharedConfig.bubbleRadius + " dp"));
        items.add(value(ID_FONT_SIZE, R.string.FluxGramFontSize, String.valueOf(SharedConfig.fontSize)));
        items.add(shadow());

        items.add(header(R.string.FluxGramPrivacy));
        items.add(check(ID_HIDE_TYPING, R.string.FluxGramHideTyping, FluxGramConfig.hideTyping()));
        items.add(check(ID_KEEP_OFFLINE, R.string.FluxGramKeepOffline, FluxGramConfig.keepOffline()));
        items.add(shadow());

        items.add(header(R.string.FluxGramChats));
        items.add(check(ID_SHOW_IDS, R.string.FluxGramShowIds, FluxGramConfig.showIds()));
        items.add(shadow());

        items.add(header(R.string.FluxGramMessageMenu));
        items.add(menuItem(ChatActivity.OPTION_REPLY, R.string.FluxGramHideReply));
        items.add(menuItem(ChatActivity.OPTION_COPY, R.string.FluxGramHideCopy));
        items.add(menuItem(ChatActivity.OPTION_FORWARD, R.string.FluxGramHideForward));
        items.add(menuItem(ChatActivity.OPTION_PIN, R.string.FluxGramHidePin));
        items.add(menuItem(ChatActivity.OPTION_DELETE, R.string.FluxGramHideDelete));
        items.add(shadow());
    }

    private Item menuItem(int option, int resId) {
        final Item item = new Item(TYPE_CHECK, 0, LocaleController.getString(resId));
        item.option = option;
        item.checked = FluxGramConfig.isMenuOptionHidden(option);
        return item;
    }

    private Item header(int resId) {
        return new Item(TYPE_HEADER, 0, LocaleController.getString(resId));
    }

    private Item check(int id, int resId, boolean checked) {
        final Item item = new Item(TYPE_CHECK, id, LocaleController.getString(resId));
        item.checked = checked;
        return item;
    }

    private Item value(int id, int resId, CharSequence value) {
        final Item item = new Item(TYPE_VALUE, id, LocaleController.getString(resId));
        item.value = value;
        return item;
    }

    private Item shadow() {
        return new Item(TYPE_SHADOW, 0, null);
    }

    private void applyBubbleRadius(int size) {
        SharedConfig.bubbleRadius = size;
        MessagesController.getGlobalMainSettings().edit().putInt("bubbleRadius", size).apply();
    }

    private void applyFontSize(int size) {
        SharedConfig.fontSize = size;
        SharedConfig.fontSizeIsDefault = false;
        SharedPreferences preferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Context.MODE_PRIVATE);
        preferences.edit().putInt("fons_size", size).apply();
        Theme.createCommonMessageResources();
    }

    private class ListAdapter extends RecyclerListView.SelectionAdapter {

        private final Context mContext;

        ListAdapter(Context context) {
            mContext = context;
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        @Override
        public int getItemViewType(int position) {
            return items.get(position).type;
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            final int type = holder.getItemViewType();
            return type == TYPE_CHECK || type == TYPE_VALUE;
        }

        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            final View view;
            switch (viewType) {
                case TYPE_HEADER:
                    view = new HeaderCell(mContext);
                    break;
                case TYPE_CHECK:
                    view = new TextCheckCell(mContext);
                    break;
                case TYPE_VALUE:
                    view = new TextCell(mContext);
                    break;
                case TYPE_SHADOW:
                default:
                    view = new ShadowSectionCell(mContext);
                    break;
            }
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
            final Item item = items.get(position);
            final boolean divider = position + 1 < items.size() && items.get(position + 1).type != TYPE_SHADOW;
            switch (item.type) {
                case TYPE_HEADER:
                    ((HeaderCell) holder.itemView).setText(item.text);
                    break;
                case TYPE_CHECK:
                    ((TextCheckCell) holder.itemView).setTextAndCheck(item.text, item.checked, divider);
                    break;
                case TYPE_VALUE:
                    ((TextCell) holder.itemView).setTextAndValue(item.text, item.value, divider);
                    break;
            }
        }
    }
}
