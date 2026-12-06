package common;
import javafx.collections.FXCollections;
import javafx.scene.control.ComboBox;
import javafx.scene.control.ListCell;
import javafx.util.StringConverter;
import java.util.List;

public final class ItemChoices{
    private static final String PROMPT="Select an item";
    private ItemChoices(){

    }
    public static void configure(ComboBox<Item> comboBox){
        comboBox.setPromptText(PROMPT);
        comboBox.setConverter(new StringConverter<Item>(){
            @Override
            public String toString(Item item){
                return label(item);
            }
            @Override
            public Item fromString(String text){
                return null;
            }
        });
        comboBox.setButtonCell(new ListCell<Item>(){
            @Override
            protected void updateItem(Item item, boolean empty){
                super.updateItem(item, empty);
                setText(empty||item==null?PROMPT:label(item));
            }
        });
    }
    public static void setItems(ComboBox<Item> comboBox, List<Item> items){
        Item previous=comboBox.getValue();
        comboBox.setItems(FXCollections.observableArrayList(items));
        select(comboBox, previous==null?null:previous.getItemId());
    }
    public static void select(ComboBox<Item> comboBox, Integer itemId){
        Item match=null;
        if (itemId!=null){
            for (Item item:comboBox.getItems()){
                if (item.getItemId()==itemId){
                    match=item;
                    break;
                }
            }
        }
        comboBox.setValue(match);
    }
    private static String label(Item item){
        return item==null?"":"#"+item.getItemId()+" - "+item.getName();
    }
}
