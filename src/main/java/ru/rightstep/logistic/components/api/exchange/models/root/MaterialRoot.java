package ru.rightstep.logistic.components.api.exchange.models.root;

import ru.rightstep.core.components.api.exchange.models.root.AbstractRootModel;
import ru.rightstep.logistic.components.api.exchange.models.MaterialModel;

import javax.xml.bind.annotation.XmlAccessType;
import javax.xml.bind.annotation.XmlAccessorType;
import javax.xml.bind.annotation.XmlElement;
import javax.xml.bind.annotation.XmlRootElement;
import java.util.List;

@XmlRootElement(name = "root")
@XmlAccessorType(XmlAccessType.FIELD)
public class MaterialRoot extends AbstractRootModel<MaterialModel> {

  public static final String NAME = "Material";

  @XmlElement(name="material")
  private List<MaterialModel> data;

  public List<MaterialModel> getData() {
    return data;
  }

  public void setData(List<MaterialModel> data) {
    this.data = data;
  }
}
