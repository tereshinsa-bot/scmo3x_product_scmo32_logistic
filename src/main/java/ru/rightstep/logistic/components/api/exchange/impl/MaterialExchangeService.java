package ru.rightstep.logistic.components.api.exchange.impl;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import ru.rightstep.core.domain.entity.EntityBase;
import ru.rightstep.core.exceptions.ApplicationException;
import ru.rightstep.logistic.components.api.exchange.models.MaterialModel;
import ru.rightstep.logistic.components.api.exchange.models.root.MaterialRoot;
import ru.rightstep.logistic.domain.entity.lgstcs.MaterialEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.Material;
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
@Service(MaterialRoot.NAME)
public class MaterialExchangeService extends AbstractObjectExchangeService<MaterialRoot, MaterialModel> {

  @Override
  protected Long createElement(MaterialModel element, int index, Long appId, Long userId) throws Exception {
    Locale locale = Locale.getDefault();

    if (StringUtils.isBlank(element.getName())) {
      throw new ApplicationException(getLabel("error.fieldIsRequired1", new Object[]{"name"}, locale));
    }

    Material material = new Material();
    material.codeMaterial = element.getCodeMaterial();
    material.name = element.getName();
    if (element.getObsoleted() != null) material.obsoleted = element.getObsoleted();

    User usr = StormEntity.findByID(User.class, userId);
    StormResult res = material.save(usr, true, false, null);
    if (!res.wasSuccessful()) {
      throw new ApplicationException(res);
    }
    return material.id;
  }

  @Override
  protected void updateElement(MaterialModel element, Long id, Long appId, Long userId) throws Exception {
    Material model = StormEntity.findByID(Material.class, id);
    if (model == null) {
      return;
    }

    User usr = StormEntity.findByID(User.class, userId);
    Locale locale = Locale.getDefault();

    List<MetaEntityField> mefs = StormEntity.getEntityColumns(model.getClass(), usr, model.id, null, null);
    Map<String, MetaEntityField> mefMap = mefs.stream().collect(Collectors.toMap(mef->mef.field_name, Function.identity()));

    Map<String, PropertyDescriptor> pdMap = getModelPropertyDescriptorsMap();

    setValIfAvail(mefMap.get("codeMaterial"), model, element, pdMap.get("codeMaterial"));
    setValIfAvail(mefMap.get("name"), model, element, pdMap.get("name"));
    setValIfAvail(mefMap.get("obsoleted"), model, element, pdMap.get("obsoleted"));

    model.checkRequiredFields(usr, locale);

    StormResult res = model.save(usr, true, false, null);
    if (!res.wasSuccessful()){
      throw new ApplicationException(res);
    }
  }

  @Override
  public Class<MaterialRoot> getRootModelClass() {
    return MaterialRoot.class;
  }

  @Override
  public Class<MaterialModel> getDataClass() {
    return MaterialModel.class;
  }

  @Override
  public Class<? extends EntityBase> getEntityClass() {
    return MaterialEntity.class;
  }
}
