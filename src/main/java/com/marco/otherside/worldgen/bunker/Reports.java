package com.marco.otherside.worldgen.bunker;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.List;

/** What those who worked in the bunker wrote (texts: tools/bunker_1106_texts.py, {@code report.otherside.<id>.<page>}). */
public final class Reports {

    private record Report(String id, String title, String author, int pages) {
    }

    private static final List<Report> ALL = List.of(new Report("security", "Diário da Guarda", "R. Mendes", 3), new Report("fish", "FF-01", "Dra. H. Vasquez", 3), new Report("division", "FF-02", "Dra. H. Vasquez", 3),
            new Report("rat", "FR-01", "Dra. H. Vasquez", 3), new Report("protocol", "Protocolo", "Segurança", 2), new Report("brute", "FB-01", "Dra. H. Vasquez", 3), new Report("surgery", "Autópsia 9", "Dr. I. Prado", 2),
            new Report("tank", "Tanque 0", "Dra. H. Vasquez", 4));

    private Reports() {
    }

    public static int count() {
        return ALL.size();
    }

    public static ItemStack book(int which) {
        Report report = ALL.get(Math.floorMod(which, ALL.size()));
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int i = 1; i <= report.pages; i++) {
            pages.add(Filterable.passThrough(Component.translatable("report.otherside." + report.id + "." + i)));
        }
        ItemStack book = new ItemStack(Items.WRITTEN_BOOK);
        book.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(report.title), report.author, 0, pages, true));
        return book;
    }
}
