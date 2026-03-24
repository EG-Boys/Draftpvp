package com.draftpvp.draft;

import com.draftpvp.DraftPvP;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.geysermc.cumulus.form.SimpleForm;
import org.geysermc.floodgate.api.FloodgateApi;
import org.geysermc.floodgate.api.player.FloodgatePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class BedrockDraftHandler {

    private final DraftPvP plugin;

    public BedrockDraftHandler(DraftPvP plugin) {
        this.plugin = plugin;
    }

    public void openBedrockDraft(Player player, DraftSession session) {
        UUID uuid = player.getUniqueId();
        FloodgatePlayer floodgatePlayer = FloodgateApi.getInstance().getPlayer(uuid);
        if (floodgatePlayer == null) return;

        showMeleeForm(player, session);
    }

    private void showMeleeForm(Player player, DraftSession session) {
        int count = plugin.getConfig().getInt("general.options-per-slot", 3);
        List<DraftItem> options = plugin.getDraftItemPool().getRandomFromCategory("melee", count);
        openCategoryForm(player, session, "Melee Weapons", options, () -> showRangedForm(player, session));
    }

    private void showRangedForm(Player player, DraftSession session) {
        int count = plugin.getConfig().getInt("general.options-per-slot", 3);
        List<DraftItem> options = plugin.getDraftItemPool().getRandomFromCategory("ranged", count);
        openCategoryForm(player, session, "Ranged Weapons", options, () -> showArmorForm(player, session));
    }

    private void showArmorForm(Player player, DraftSession session) {
        List<DraftItem> allArmorOptions = new ArrayList<>();
        String[] armorCategories = {"armor_helmet", "armor_chestplate", "armor_leggings", "armor_boots"};
        for (String cat : armorCategories) {
            allArmorOptions.addAll(plugin.getDraftItemPool().getRandomFromCategory(cat, 2));
        }
        openCategoryForm(player, session, "Armor Pieces", allArmorOptions, () -> showUtilityForm(player, session));
    }

    private void showUtilityForm(Player player, DraftSession session) {
        int count = plugin.getConfig().getInt("general.options-per-slot", 3);
        List<DraftItem> options = plugin.getDraftItemPool().getRandomFromCategory("utility", count);
        openCategoryForm(player, session, "Utilities", options, () -> handleLegendaryStep(player, session));
    }

    private void openCategoryForm(Player player, DraftSession session, String title, List<DraftItem> options, Runnable nextStep) {
        SimpleForm.Builder form = SimpleForm.builder()
                .title("§1§l" + title)
                .content("§6Budget: §e" + session.getRemainingPoints() + " Points\n§7Select items to purchase:");

        for (DraftItem item : options) {
            String name = item.getName() != null ? item.getName() : item.getMaterial().name();
            form.button("§l" + name + "\n§8Cost: §e" + item.getCost());
        }

        form.button("§a§lNEXT CATEGORY");
        form.button("§c§lFINISH DRAFT");

        form.validResultHandler(response -> {
            int index = response.clickedButtonId();
            if (index < options.size()) {
                DraftItem item = options.get(index);
                String name = item.getName() != null ? item.getName() : item.getMaterial().name();
                if (session.purchaseItem(item)) {
                    player.sendMessage(ChatColor.GREEN + "✔ Purchased " + name);
                    if (session.getRemainingPoints() <= 0) {
                        plugin.getDraftManager().finishDraft(player, false);
                    } else {
                        openCategoryForm(player, session, title, options, nextStep);
                    }
                } else {
                    player.sendMessage(ChatColor.RED + "✘ Not enough points!");
                    openCategoryForm(player, session, title, options, nextStep);
                }
            } else if (index == options.size()) {
                nextStep.run();
            } else {
                plugin.getDraftManager().finishDraft(player, false);
            }
        });

        FloodgateApi.getInstance().getPlayer(player.getUniqueId()).sendForm(form);
    }

    private void handleLegendaryStep(Player player, DraftSession session) {
        if (!session.hasLegendarySlot()) {
            plugin.getDraftManager().finishDraft(player, false);
            return;
        }

        DraftItem legendary = plugin.getDraftItemPool().getRandomLegendary();
        if (legendary == null) {
            plugin.getDraftManager().finishDraft(player, false);
            return;
        }

        session.setLegendaryItem(legendary);
        String name = legendary.getName() != null ? legendary.getName() : legendary.getMaterial().name();

        SimpleForm.Builder form = SimpleForm.builder()
                .title("§d§l★ LEGENDARY SLOT ★")
                .content("§7You earned a legendary item for your killstreak!")
                .button("§lCLAIM " + name + "\n§d§lFREE")
                .button("§c§lSKIP & FINISH");

        form.validResultHandler(response -> {
            if (response.clickedButtonId() == 0) {
                session.getSelectedItems().add(legendary);
                player.sendMessage(ChatColor.LIGHT_PURPLE + "★ Claimed Legendary: " + name);
            }
            plugin.getDraftManager().finishDraft(player, false);
        });

        FloodgateApi.getInstance().getPlayer(player.getUniqueId()).sendForm(form);
    }
}