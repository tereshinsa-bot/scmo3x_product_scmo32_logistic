package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.MVZModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class MVZRoot extends AbstractRootModel<MVZModel> {
  public static final String NAME = "MVZ";

  @XmlElement(name="analyticalObject")
  private List<MVZModel> data;

  public List<MVZModel> getData() {
    return data;
  }

  public void setData(List<MVZModel> data) {
    this.data = data;
  }

}
