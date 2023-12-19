package ru.rightstep.logistic.models.scmo_mdm;

import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.logistic.domain.entity.mdm.ContractorLogisticEntity;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_hrm.Employee;
import ru.rightstep.scmo.models.scmo_mdm.Contractor;
import ru.rightstep.scmo.models.scmo_mdm.ContractorLog;
import ru.rightstep.scmo.storm.AbstractStormExtension;
import ru.rightstep.scmo.storm.annotation.*;

import java.time.LocalDateTime;

import static ru.rightstep.scmo.models.scmo_mdm.Contractor.*;

public class ContractorLogistic extends AbstractStormExtension<ContractorLog> {

  @StormColumn(orderNum = 75, useOnEdit = false)
  @StormLang(ru = "Дата снятия с учета", en = "Date off")
  @StormJPA("dateOff")
  public LocalDateTime date_off;

  @StormColumn(orderNum = 171)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Ответственный от Корпорации", en = "Responsible from FRC")
  @StormEntityRef(lazyLinkTo = Employee.class/*TODO, backFilterJS = "bf().eq('!frc_id', O.frc_id).endBf"*/)
  public Long responsible_id;

  @StormColumn(orderNum = 172)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Холдинг", en = "Holding")
  @StormEntityRef(lazyLinkTo = Contractor.class)
  public Long holding_id;

  @StormColumn(orderNum = 173)
  @StormFieldGroup(fieldGroupName = FIELD_GROUP_NAME_PROPS)
  @StormLang(ru = "Идентификационный код поставщика", en = "Supplier Identification Code")
  @StormJPA("supplierCode")
  public String supplier_code;


  @Override
  public void overrideColEach(MetaEntityField mef) {
    super.overrideColEach(mef);

    switch (mef.field_name) {
      case "active":
        mef.use_on_edit = true;
        break;
      case "description":
        mef.columnNameRU = "Наименование полное";
        break;
      case "is_customer":
        mef.columnNameRU = "Покупатель";
        break;
      case "str_code":
        mef.use_on_edit = false;
        break;
      case "iec":
      case "taxpayer_number":
        mef.is_screen_required = true;
        break;
    }
  }

  @Override
  public Class<? extends EntityBase> getJPAEntityClass() {
    return ContractorLogisticEntity.class;
  }

  @Override
  public String getMappedByField() {
    return "contractor";
  }

}
