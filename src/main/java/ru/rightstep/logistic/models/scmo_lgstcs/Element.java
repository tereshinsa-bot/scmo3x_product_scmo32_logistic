package ru.rightstep.logistic.models.scmo_lgstcs;

import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_mdm.Item;
import ru.rightstep.scmo.models.scmo_mdm.ItemType;
import ru.rightstep.scmo.storm.StormAction;
import ru.rightstep.scmo.storm.annotation.StormCachedEntity;
import ru.rightstep.scmo.storm.annotation.StormEntityConfig;
import ru.rightstep.scmo.storm.annotation.StormLang;
import ru.rightstep.scmo.storm.columnsearch.Search;

import java.util.*;

@StormLang(ru = "Элементы", en = "Elements")
@StormCachedEntity
@StormEntityConfig(disableDelete = true, disableCreate = true, disableCopy = true, disableEdit = true, disableSave = true)
public class Element extends Item {

  @Override
  public void overrideColEach(MetaEntityField mef) {
    Set<String> overrideColsSet = new HashSet<>(Arrays.asList("name", "description", "str_code"));
    if (mef.field_name.equals("itemtype_id")) {
      mef.back_filter_js = "bf().eqUnq('!item_type', 'LOGISTICS_PSEUDOPRODUCTS').endBf";
    }
    if (!overrideColsSet.contains(mef.field_name)) {
      mef.use_on_table = false;
    } else {
      mef.use_on_table = true;
      mef.show_on_table = true;
    }
  }

  @Override
  public List<StormAction<?>> getAvailableActions(UserBase usr) {
    return Collections.emptyList();
  }

  @Override
  public Search prepareSearch(UserBase usr, Search colSearch) {
    if (colSearch == null) {
      colSearch = new Search();
    }
    colSearch.eqUnquoted("!itemtype_itemType", ItemType.ITEM_TYPE.LOGISTICS_PSEUDOPRODUCTS.name());
    return colSearch;
  }
}