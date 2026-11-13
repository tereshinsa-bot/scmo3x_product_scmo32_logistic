package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.DangerClassesModel;
import ru.rightstep.logistic.components.api.exchange.models.root.DangerClassesRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.DangerClassesEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.DangerClasses;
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

/** Сервис загрузки Классов опасности */
@Service(DangerClassesRoot.NAME)
public class DangerClassesExchangeService extends AbstractObjectExchangeService<DangerClassesRoot, DangerClassesModel> {

  @Override
  protected Long createElement(DangerClassesModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getHazardClass())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"hazardClass"}, locale));
    }

    DangerClasses rec = new DangerClasses();
    rec.str_code = element.getCode();
    rec.name = element.getName();
    rec.description = element.getDescription();
    rec.hazardClass = element.getHazardClass();
    rec.unNumber = element.getUnNumber();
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
  protected void updateElement(DangerClassesModel element, Long id, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    DangerClasses rec = StormEntity.findByID(DangerClasses.class, id);

    if (rec != null) {

      User usr = StormEntity.findByIDRO(User.class, userId);

      List<MetaEntityField> mefs = StormEntity.getEntityColumns(rec.getClass(), usr, rec.id, null, null);
      Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef -> mef.field_name, Function.identity()));

      Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

      setValIfAvail(mefMap.get("str_code"), rec, element, pdMap.get("code"));
      setValIfAvail(mefMap.get("name"), rec, element, pdMap.get("name"));
      setValIfAvail(mefMap.get("description"), rec, element, pdMap.get("description"));
      setValIfAvail(mefMap.get("hazardClass"), rec, element, pdMap.get("hazardClass"));
      setValIfAvail(mefMap.get("unNumber"), rec, element, pdMap.get("unNumber"));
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
  public Class<DangerClassesRoot> getRootModelClass() {
    return DangerClassesRoot.class;
  }

  @Override
  public Class<DangerClassesModel> getDataClass() {
    return DangerClassesModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return DangerClassesEntity.class;
  }

}
