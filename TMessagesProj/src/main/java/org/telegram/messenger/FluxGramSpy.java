package org.telegram.messenger;

import android.util.SparseArray;

import androidx.collection.LongSparseArray;

import org.telegram.messenger.support.LongSparseIntArray;

import java.util.ArrayList;

/**
 * Glue between Telegram's message lifecycle and the FluxGram "Spy" storage.
 */
public class FluxGramSpy {

    private static MessageObject findMessage(MessagesController controller, long dialogId, int mid) {
        MessageObject object = controller.dialogMessagesByIds.get(mid);
        if (object != null) {
            return object;
        }
        try {
            ArrayList<MessageObject> messages = controller.dialogMessage.get(dialogId);
            if (messages != null) {
                for (int i = 0; i < messages.size(); i++) {
                    MessageObject item = messages.get(i);
                    if (item != null && item.getId() == mid) {
                        return item;
                    }
                }
            }
        } catch (Exception ignore) {
        }
        return null;
    }

    /**
     * Saves deleted messages and, when spy mode is enabled, keeps them visible in
     * the chat with a "deleted" marker.
     *
     * @return the same map, with kept messages removed from it
     */
    public static LongSparseArray<ArrayList<Integer>> processDeletedMessages(MessagesController controller, LongSparseArray<ArrayList<Integer>> map, boolean fromServer) {
        if (map == null || !FluxGramConfig.spySaveDeleted()) {
            return map;
        }
        LongSparseIntArray readMarks = null;
        boolean keptAny = false;
        for (int i = map.size() - 1; i >= 0; i--) {
            final long dialogId = map.keyAt(i);
            final ArrayList<Integer> ids = map.valueAt(i);
            if (ids == null) {
                map.removeAt(i);
                continue;
            }
            for (int j = ids.size() - 1; j >= 0; j--) {
                final int mid = ids.get(j);
                MessageObject object = findMessage(controller, dialogId, mid);
                if (object == null || object.isOutOwner()) {
                    continue;
                }
                final long realDialogId = object.getDialogId();
                FluxGramSpyDatabase.saveDeletedMessage(controller.currentAccount, realDialogId, object.messageOwner);
                if (!fromServer) {
                    continue;
                }
                object.messageOwner.fluxgramDeleted = true;
                keptAny = true;
                ids.remove(j);
                if (readMarks == null) {
                    readMarks = new LongSparseIntArray();
                }
                readMarks.put(realDialogId, Math.max(readMarks.get(realDialogId), mid));
            }
            if (ids.isEmpty()) {
                map.removeAt(i);
            }
        }
        if (readMarks != null) {
            controller.getMessagesStorage().updateDialogsWithReadMessages(readMarks, null, null, null, true);
            controller.getMessagesStorage().markMessagesAsRead(readMarks, null, null, true);
        }
        if (keptAny) {
            final int account = controller.currentAccount;
            AndroidUtilities.runOnUIThread(() -> NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_ALL));
        }
        return map;
    }

    public static ArrayList<Integer> processDeletedList(MessagesController controller, long dialogId, ArrayList<Integer> ids, boolean fromServer) {
        if (ids == null || !FluxGramConfig.spySaveDeleted()) {
            return ids;
        }
        LongSparseArray<ArrayList<Integer>> map = new LongSparseArray<>();
        map.put(dialogId, new ArrayList<>(ids));
        processDeletedMessages(controller, map, fromServer);
        ArrayList<Integer> result = map.get(dialogId);
        return result == null ? new ArrayList<>() : result;
    }
}
