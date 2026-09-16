package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.DangerClassesModel;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class DangerClassesRoot extends AbstractRootModel<DangerClassesModel> {
  public static final String NAME = "DangerClassesRoot";

  @XmlElement(name="dangerClasses")
  private List<DangerClassesModel> data;

  public List<DangerClassesModel> getData() {
    return data;
  }

  public void setData(List<DangerClassesModel> data) {
    this.data = data;
  }

}
