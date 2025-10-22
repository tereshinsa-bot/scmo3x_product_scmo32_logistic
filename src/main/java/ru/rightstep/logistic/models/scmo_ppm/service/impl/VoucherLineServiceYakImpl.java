package ru.rightstep.logistic.models.scmo_ppm.service.impl;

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

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ServiceLeverageDocument;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityField;
import ru.rightstep.scmo.models.scmo_adm.MetaEntityRef;
import ru.rightstep.scmo.models.scmo_ppm.VoucherLine;
import ru.rightstep.scmo.models.scmo_ppm.service.impl.VoucherLineServiceImpl;

import java.util.List;

/** Сервис для работы со строками Актов */
@Service(VoucherLineServiceYakImpl.BEAN_NAME)
@OverrideBean(VoucherLineServiceImpl.BEAN_NAME)
public class VoucherLineServiceYakImpl extends VoucherLineServiceImpl {

  public static final String BEAN_NAME = "VoucherLineServiceYak";

  @Autowired
  private ServiceLeverageDocument documentService;


  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  @Override
  public boolean overrideMetaEntityRefs(MetaEntityField mef, List<MetaEntityRef> refs, VoucherLine model) {
    if (mef == null || mef.field_name == null) {
      return false;
    }
    boolean ret = super.overrideMetaEntityRefs(mef, refs, model);
    if (mef.field_name.equals("document_id")) {
      Long documentId = (Long) model.externalCols.get(mef.field_name);
      documentService.findAndAddMetaEntityRef(documentId, null, refs);
      return true;
    }
    return ret;
  }

}
