package de.swfdtf.ui;

import de.swfdtf.liveops.NewsItem;

import java.util.List;

/**
 * Anzeige der Ankündigungen aus dem signierten Feed ({@code #5851}). Je Eintrag ein Textelement mit der ID
 * {@link #ITEM_ID}; ohne Einträge (etwa bei ungültiger Signatur) bleibt die Liste leer.
 */
public final class NewsFeedPanel {

    /** ID der Textelemente für Ankündigungen. */
    public static final String ITEM_ID = "news-item";

    private NewsFeedPanel() {
    }

    /**
     * Baut die Liste der Ankündigungen.
     *
     * @param items bereinigte Einträge aus dem Feed
     * @return Container mit einem Textelement je Eintrag
     */
    public static VBox panel(List<NewsItem> items) {
        VBox box = new VBox().setSpacing(8.0f);
        for (NewsItem item : items) {
            String header = item.date().isEmpty() ? item.title() : item.title() + " (" + item.date() + ")";
            String text = item.body().isEmpty() ? header : header + "\n" + item.body();
            box.addChild(new TextWidget(text).setId(ITEM_ID));
        }
        return box;
    }
}
