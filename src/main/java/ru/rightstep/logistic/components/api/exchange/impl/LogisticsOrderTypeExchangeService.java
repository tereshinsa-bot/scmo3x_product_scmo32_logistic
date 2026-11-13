package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.LogisticsOrderTypeModel;
import ru.rightstep.logistic.components.api.exchange.models.root.LogisticsOrderTypeRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.LogisticsOrderTypeEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.LogisticsOrderType;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;
import ru.rightstep.scmo.utils.ScmoTools;

import java.beans.PropertyDescriptor;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Сервис загрузки тарифных ставок */
@Service(LogisticsOrderTypeRoot.NAME)
public class LogisticsOrderTypeExchangeService extends AbstractObjectExchangeService<LogisticsOrderTypeRoot, LogisticsOrderTypeModel> {

  @Override
  protected Long createElement(LogisticsOrderTypeModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }

    LogisticsOrderType rec = new LogisticsOrderType();
    rec.str_code = element.getCode();
    rec.name = element.getName();
    rec.priority = element.getPriority();
    rec.approval_time = element.getApprovalTime();
    rec.obsoleted = ScmoTools.coalesce(element.getObsoleted(), false);

    // UDF
    setUDFVals(element, rec);

    User usr = StormEntity.findByIDRO(User.class, userId);
    StormResult res = rec.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res.getLastMessage());
    }

    return rec.id;
  }

  @Override
  protected void updateElement(LogisticsOrderTypeModel element, Long id, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    LogisticsOrderType rec = StormEntity.findByID(LogisticsOrderType.class, id);

    if (rec != null) {

      User usr = StormEntity.findByIDRO(User.class, userId);

      List<MetaEntityField> mefs = StormEntity.getEntityColumns(rec.getClass(), usr, rec.id, null, null);
      Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef -> mef.field_name, Function.identity()));

      Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

      setValIfAvail(mefMap.get("str_code"), rec, element, pdMap.get("code"));
      setValIfAvail(mefMap.get("name"), rec, element, pdMap.get("name"));
      setValIfAvail(mefMap.get("priority"), rec, element, pdMap.get("priority"));
      setValIfAvail(mefMap.get("approval_time"), rec, element, pdMap.get("approvalTime"));
      setValIfAvail(mefMap.get("obsoleted"), rec, element, pdMap.get("obsoleted"));
      // UDF
      setUDFValsIfAvail(mefMap, rec, element, pdMap);

      rec.checkRequiredFields(usr, locale);

      StormResult res = rec.save(usr, true, false, null);
      if (!res.wasSuccessful()) {
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

  @Override
  public Class<LogisticsOrderTypeRoot> getRootModelClass() {
    return LogisticsOrderTypeRoot.class;
  }

  @Override
  public Class<LogisticsOrderTypeModel> getDataClass() {
    return LogisticsOrderTypeModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return LogisticsOrderTypeEntity.class;
  }

}
