package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.AnalyticalObjectModel;
import ru.rightstep.logistic.components.api.exchange.models.root.AnalyticalObjectRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.AnalyticalObjectEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.AnalyticalObject;
import ru.rightstep.scmo.components.api.exchange.impl.AbstractObjectExchangeService;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.User;
import ru.rightstep.scmo.storm.StormResult;
import ru.rightstep.scmo.storm.base.StormEntity;

import java.beans.PropertyDescriptor;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Сервис загрузки кодов ОАУ */
@Service(AnalyticalObjectRoot.NAME)
public class AnalyticalObjectExchangeService extends AbstractObjectExchangeService<AnalyticalObjectRoot, AnalyticalObjectModel> {

  @Override
  protected Long createElement(AnalyticalObjectModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();
    checkElement(element, locale);
    AnalyticalObject rec = new AnalyticalObject();
    rec.str_code = element.getCode();
    rec.name = element.getName();
    rec.obsoleted = element.getObsoleted();

    // UDF
    setUDFVals(element, rec);

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = rec.save(usr, true, false, null);
    if(!res.wasSuccessful()){
      throw new ApplicationException(res.getLastMessage());
    }

    return rec.id;
  }

	@Override
  protected void updateElement(AnalyticalObjectModel element, Long id, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();
    checkElement(element, locale);

    AnalyticalObject rec = StormEntity.findByID(AnalyticalObject.class, id);

    if (rec != null) {

      User usr = StormEntity.findByID(User.class, userId);

      List<MetaEntityField> mefs = StormEntity.getEntityColumns(rec.getClass(), usr, rec.id, null, null);
      Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));

      Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

      setValIfAvail(mefMap.get("str_code"), rec, element, pdMap.get("code"));
      setValIfAvail(mefMap.get("name"), rec, element, pdMap.get("name"));
      setValIfAvail(mefMap.get("obsoleted"), rec, element, pdMap.get("obsoleted"));

			// UDF
      setUDFValsIfAvail(mefMap, rec, element, pdMap);

      rec.checkRequiredFields(usr, locale);

      StormResult res = rec.save(usr, true, false, null);
      if (!res.wasSuccessful()){
        throw new ApplicationException(res.getLastMessage());
      }
    }
  }

	protected void checkElement(AnalyticalObjectModel element, Locale locale) throws Exception {
    if(element.getCode() == null) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"code"}, locale));
    }

    if(StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }

  }

  @Override
  public Class<AnalyticalObjectRoot> getRootModelClass() { return AnalyticalObjectRoot.class; }

  @Override
  public Class<AnalyticalObjectModel> getDataClass() { return AnalyticalObjectModel.class; }

  @Override
  public Class<? extends EntityBase> getEntityClass() { return AnalyticalObjectEntity.class; }

}
