package ru.rightstep.logistic.models.scmo_mdm;

/*-
 * #%L
 * RightStep SCMO
 * %%
 * Copyright (C) ООО «Райтстеп»
 * %%
 * Права на данное программное обеспечение (программу для ЭВМ) защищены законодательно.
 *
 * Запуск, копирование, модификация, доработка, передача программы, целиком или частично, в том числе ее
 * исполнимых или исходных кодов  и  сопроводительной  документации  и  других элементов,  а также любое
 * другое использование программы, возможны только с разрешения правообладателя.
 *
 * Любое нарушение прав правообладателя может повлечь серьезную гражданскую и уголовную ответственность.
 * #L%
 */

import org.springframework.context.ApplicationContext;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.mdm.ItemLogisticEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.ServiceType;
import ru.rightstep.scmo.domain.entity.mdm.ContractorAddressEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.*;
import ru.rightstep.scmo.models.scmo_mdm.service.IClassifierService;
import ru.rightstep.scmo.models.scmo_sys.LastFieldKey;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.Storm;
import ru.rightstep.scmo.storm.annotation.*;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.storm.columnsearch.Search;
import ru.rightstep.scmo.storm.meta.StormWidgetParamsMeta;
import ru.rightstep.scmo.utils.ScmoTools;

import javax.persistence.EntityManager;
import java.util.List;
import java.util.Locale;

import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_RECEIVER;
import static ru.rightstep.logistic.models.scmo_pdm.RouteRevisionLogistic.JS_VALID_ADDRESS_BY_SHIPPER;
import static ru.rightstep.scmo.domain.entity.mdm.ItemTypeEntity.Codes.STANDARD_ROUTES;

public class ItemLogistic extends AbstractStormExtension<Item> {

  @StormColumn(orderNum = 123, showOnTable = false, widgetType = StormColumn.widget.treeselect,
    widgetParms = @StormWidgetParams(
      iconConfig = @StormIconConfig(showIconGetter = "hasLogisticClassificationAttributes")
    )
  )
  @StormCrudLookup(
    hasRecord = true,
    titleGetter = "logisticClassification_name",
    links = {
      @StormEntityRef(
        lazyLinkTo = ClassifierAttrEntityValueComplex.class,
        backFilterJS = "bf().eqUnq('!classifier_id', O.logisticClassification_id).eqUnq('!entity_id', O.id).endBf",
        showDetailedView = true,
        tabLang = @StormLang(ru = "Значения параметров", en = "Value of parameters")
      )
    }
  )
  @StormFieldGroup(fieldGroupName = Item.GROUP.CONST.PARAMETERS_CONFIGURATION)
  @StormEntityRef(lazyLinkTo = Classifier.class, backFilterJS = "bf().eq('!parent_code', 'LOGISTIC_ROUTE').endBf")
  @StormLang(ru = "Конфигуратор логистических маршрутов", en = "Logistic route conf")
  public Long logisticClassification_id;

  @StormColumn(useOnTable = false)
  public String logisticClassification_name;

  public boolean getHasLogisticClassificationAttributes() {
    if (this.id == null) {
      return false;
    }
    return hasClassifierAttributes(this.logisticClassification_id);
  }

  private boolean hasClassifierAttributes(Long classifierId) {
    if (classifierId == null) {
      return false;
    }
    IClassifierService service = Storm.getBean(IClassifierService.class);
    return service.hasAttributes(classifierId);
  }

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Тип", en = "Resource group type")
  @StormEntityRef(lazyLinkTo = ServiceType.class)
  public Long serviceType_id;

  @StormColumn(useOnTable = false)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormLang(ru = "Грузоотправитель", en = "Shipper")
  @StormValidator(screenRequired = true)
  public Long shipper_id;

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Адрес грузоотправителя", en = "Shipper address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.shipper_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_SHIPPER)
  public Long shipperAddress_id;

  @StormColumn(useOnTable = false)
  @StormEntityRef(lazyLinkTo = Contractor.class)
  @StormLang(ru = "Грузополучатель", en = "Receiver")
  @StormValidator(screenRequired = true)
  public Long receiver_id;

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Адрес грузополучателя", en = "Receiver address")
  @StormEntityRef(lazyLinkTo = ContractorAddress.class,
    backFilterJS = "bf().eqUnq('!contractor_id', O.receiver_id).eq('!address_type', '" + ContractorAddressEntity.ADDRESS_TYPE.CONST.SHIPPING + "').endBf")
  @StormValidator(screenRequired = true, js = JS_VALID_ADDRESS_BY_RECEIVER)
  public Long receiverAddress_id;

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Ответственный", en = "Foreman")
  @StormEntityRef(lazyLinkTo = Employee.class)
  public Long foreman_id;

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Исполнитель", en = "Contractor")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long contractor_id;

  @StormColumn(useOnTable = false)
  @StormLang(ru = "Договор", en = "Contract")
  @StormEntityRef(lazyLinkTo = Contract.class, backFilterJS = "bf().eqUnq('!contractor_id', O.contractor_id).endBf")
  public Long contract_id;


  @Override
  public List<MetaEntityField> overrideCols(UserBase usr, List<MetaEntityField> cols, Search colSearch, StormEntity model, StormWidgetParamsMeta.Contexts contextWp) {
    super.overrideCols(usr, cols, colSearch, model, contextWp);

    if (ScmoTools.isNotEmptyId(model.id)) {
      Item item = (Item) model;
      cols.forEach(mef -> {
        switch (mef.field_name) {
          case "str_code":
            boolean isStandardRoute = StormEntity.byIDRO(ItemType.class, item.itemtype_id)
              .filter(type -> STANDARD_ROUTES.equals(type.str_code)).isPresent();
            if (isStandardRoute) {
              mef.use_on_create = false;
              mef.use_on_edit = false;
              mef.use_on_copy = false;
            }
            break;
        }
      });
    }
    return cols;
  }

  @Override
  public void validateBeforeSave(StormEntity model, EntityBase entity, Locale locale, StormWidgetParamsMeta.Contexts context, EntityManager em, ApplicationContext appContext, UserBase usr) throws Exception {
    Item item = (Item) model;
    if (item.str_code != null) {
      try {
        Integer.parseInt(item.str_code);
      } catch (NumberFormatException e) {
        boolean isStandardRoute = StormEntity.byIDRO(ItemType.class, item.itemtype_id)
          .filter(type -> STANDARD_ROUTES.equals(type.str_code)).isPresent();
        if (isStandardRoute) {
          int s_code = Integer.parseInt(LastFieldKey.createLastFieldKey(usr, Item.class, "str_code", "", null));
          item.str_code = Integer.toString(s_code);
        }
      }
    }
    super.validateBeforeSave(model, entity, locale, context, em, appContext, usr);
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return ItemLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "item";
  }
}
