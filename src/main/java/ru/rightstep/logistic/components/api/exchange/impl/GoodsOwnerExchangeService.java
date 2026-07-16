package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.GoodsOwnerModel;
import ru.rightstep.logistic.components.api.exchange.models.root.GoodsOwnerRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.GoodsOwnerEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.GoodsOwner;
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

/**
 * Сервис загрузки Источник финансирования
 */
@Service(GoodsOwnerRoot.NAME)
public class GoodsOwnerExchangeService extends AbstractObjectExchangeService<GoodsOwnerRoot, GoodsOwnerModel> {

  @Override
  protected Long createElement(GoodsOwnerModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }

    GoodsOwner goodsOwner = new GoodsOwner();
    goodsOwner.str_code = element.getCode();
    goodsOwner.name = element.getName();
    if (element.getDefaultValue() != null) goodsOwner.default_value = element.getDefaultValue();
    if (element.getObsoleted() != null) goodsOwner.obsoleted = element.getObsoleted();

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = goodsOwner.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
    return goodsOwner.id;
  }

  @Override
  protected void updateElement(GoodsOwnerModel element, Long id, Long appId, Long userId) throws Exception {
    GoodsOwner model = StormEntity.findByID(GoodsOwner.class, id);
    if (model == null) {
      return;
    }

    User usr = StormEntity.findByID(User.class, userId);
    Locale locale = Locale.getDefault();

    List<MetaEntityField> mefs = StormEntity.getEntityColumns(model.getClass(), usr, model.id, null, null);
    Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));

    Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

    setValIfAvail(mefMap.get("str_code"), model, element, pdMap.get("code"));
    setValIfAvail(mefMap.get("name"), model, element, pdMap.get("name"));
    setValIfAvail(mefMap.get("default_value"), model, element, pdMap.get("defaultValue"));
    setValIfAvail(mefMap.get("obsoleted"), model, element, pdMap.get("obsoleted"));

    model.checkRequiredFields(usr, locale);

    StormResult res = model.save(usr, true, false, null);
    if (!res.wasSuccessful()){
      throw new ApplicationException(res);
    }
  }

  @Override
  public Class<GoodsOwnerRoot> getRootModelClass() {
    return GoodsOwnerRoot.class;
  }

  @Override
  public Class<GoodsOwnerModel> getDataClass() {
    return GoodsOwnerModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return GoodsOwnerEntity.class;
  }
}
