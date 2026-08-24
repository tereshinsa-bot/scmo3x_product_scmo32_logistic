package ru.rightstep.logistic.models.scmo_jm.service.impl;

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
import ru.rightstep.core.annotations.OverrideBean;
import ru.rightstep.core.utils.JPAHelper;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticEntity;
import ru.rightstep.logistic.domain.entity.jm.JobComponentLogisticViewEntity;
import ru.rightstep.scmo.domain.entity.jm.JobComponentViewEntity;
import ru.rightstep.scmo.models.scmo_jm.service.impl.JobComponentServiceImpl;

import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Map;

@Service(JobComponentServiceImplLg.BEAN_NAME)
@OverrideBean(JobComponentServiceImpl.BEAN_NAME)
public class JobComponentServiceImplLg extends JobComponentServiceImpl {

  public final static String BEAN_NAME = "JobComponentServiceImplLg";

  @Override
  protected void deleteOther(List<Long> jcIds, EntityManager em) {
    if (jcIds == null || jcIds.isEmpty()) {
      return;
    }
    int limit = 10000;
    JPAHelper.splitInQuery("delete from JobComponentLogisticEntity e where e.jobcomponent.id in (:ids)", false,
      "ids", jcIds, limit, null, em);

    // Выкидываем из EntityManager все удаленное, иначе могут быть ошибки  "object references an unsaved transient instance - save the transient instance before flushing... "
    Map<Class<?>, List<Object>> getManagedEntitiesMap = JPAHelper.getManagedEntitiesMap(em);
    for (Class<?> cls : getManagedEntitiesMap.keySet()) {
      if (cls.equals(JobComponentLogisticEntity.class)) {
        List<Object> l = getManagedEntitiesMap.get(cls);
        detachEntityByFilter(JobComponentLogisticEntity.class, jcl -> jcIds.contains(jcl.getJobcomponent().getId()), l, em);
      } else if (cls.equals(JobComponentLogisticViewEntity.class)){
        List<Object> l = getManagedEntitiesMap.get(cls);
        l.stream()
          .map(o->(JobComponentLogisticViewEntity)o)
          .filter(f -> jcIds.contains(f.getJobcomponent().getId()))
          .forEach(ent->em.detach(ent));
      }

    }
  }

}
