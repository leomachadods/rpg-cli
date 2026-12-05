package dete.org.gdx.ui;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import dete.org.core.inventory.Inventory;
import dete.org.core.inventory.Item;

import java.util.List;
import java.util.function.IntConsumer;

/**
 * Clean 8-slot RPG inventory modal allowing item selection (1..8) or canceling
 * back to combat (0) without consuming a turn.
 */
public final class InventoryModal extends Table {

    private static final int SLOT_COUNT = 8;

    private final Skin skin;
    private final Table gridTable;
    private final Label feedbackLabel;
    private final IntConsumer onSelectNumber;

    public InventoryModal(Skin skin, IntConsumer onSelectNumber) {
        super(skin);
        this.skin = skin;
        this.onSelectNumber = onSelectNumber;

        setFillParent(true);
        setVisible(false);

        Table card = new Table(skin);
        card.setBackground(skin.getDrawable("modal"));
        card.pad(18f);

        Label title = new Label("Backpack", skin, "title");
        card.add(title).colspan(2).left().padBottom(8f).row();

        feedbackLabel = new Label("Select a slot to use an item.", skin, "muted");
        card.add(feedbackLabel).colspan(2).left().padBottom(12f).row();

        gridTable = new Table(skin);
        card.add(gridTable).colspan(2).growX().padBottom(14f).row();

        TextButton cancelBtn = new TextButton("[0 / Esc] Back", skin);
        cancelBtn.addListener(new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                onSelectNumber.accept(0);
            }
        });
        card.add(cancelBtn).right().colspan(2).minWidth(238f).height(42f);

        add(card).width(680f);
    }

    public void refresh(List<Inventory.InventorySlot> slots, String hintText) {
        gridTable.clearChildren();
        feedbackLabel.setText(hintText != null && !hintText.isBlank()
                ? hintText
                : "Select an item [1-8]. Cancel keeps your turn.");

        for (int i = 0; i < SLOT_COUNT; i++) {
            final int slotNumber = i + 1;
            Table cell = new Table(skin);
            cell.setBackground(skin.getDrawable("panel"));
            cell.pad(8f);

            if (i < slots.size()) {
                Inventory.InventorySlot slot = slots.get(i);
                Item item = slot.getItem();
                TextButton btn = new TextButton(
                        "[" + slotNumber + "] " + item.getName() + "  x" + slot.getQuantity(),
                        skin,
                        "compact"
                );
                btn.addListener(new ChangeListener() {
                    @Override
                    public void changed(ChangeEvent event, Actor actor) {
                        onSelectNumber.accept(slotNumber);
                    }
                });
                Label desc = new Label(item.getDescription(), skin, "muted");
                cell.add(btn).growX().height(34f).row();
                cell.add(desc).left().padTop(4f);
            } else {
                Label empty = new Label("[" + slotNumber + "] -- Empty Slot --", skin, "muted");
                cell.add(empty).left().height(54f);
            }

            gridTable.add(cell).width(310f).pad(4f);
            if (i % 2 == 1) {
                gridTable.row();
            }
        }
    }
}
