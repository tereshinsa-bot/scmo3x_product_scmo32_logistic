package ru.rightstep.logistic.models.scmo_lgstcs.service.impl;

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

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.rightstep.core.components.services.impl.ServiceCommon;
import ru.rightstep.logistic.domain.entity.lgstcs.ContainerEntity;
import ru.rightstep.logistic.domain.entity.lgstcs.ContractorPackageEntity;
import ru.rightstep.logistic.models.scmo_lgstcs.service.ContractorPackageService;
import ru.rightstep.scmo.domain.entity.mdm.ContractorEntity;
import ru.rightstep.scmo.models.scmo_adm.UserBase;
import ru.rightstep.scmo.models.scmo_adm.UserMessageLevel;

import java.math.BigDecimal;

@Service(ContractorPackageService.NAME)
public class ContractorPackageServiceImpl extends ServiceCommon implements ContractorPackageService {

  @Override
  @Transactional(transactionManager = "transactionManager", propagation = Propagation.REQUIRED)
  public void saveIfNotExists(Long supplierId, Long containerId, BigDecimal dimLength, BigDecimal dimWidth, BigDecimal dimHeight) {
    if (supplierId == null || containerId == null || dimLength == null || dimWidth == null || dimHeight == null) {
      return;
    }
    boolean notExists = entityManager.createQuery(
        "select 1 from ContractorPackageEntity where contractor.id = :supplier and container.id = :container " +
                "and dimLength = :length and dimWidth = :width and dimHeight = :height")
      .setParameter("supplier", supplierId).setParameter("container", containerId)
      .setParameter("length", dimLength).setParameter("width", dimWidth).setParameter("height", dimHeight)
      .setMaxResults(1).getResultList().isEmpty();

    if (notExists) {
      ContractorPackageEntity cp = new ContractorPackageEntity();
      cp.setContractor(entityManager.getReference(ContractorEntity.class, supplierId));
      cp.setContainer(entityManager.getReference(ContainerEntity.class, containerId));
      cp.setDimLength(dimLength);
      cp.setDimWidth(dimWidth);
      cp.setDimHeight(dimHeight);
      entityManager.persist(cp);
    }
  }
}
