package org.javaarchitect.model;

public enum Stereotype {
    NONE("None"),
    APPLICATION_SERVICE("ApplicationService"),
    DOMAIN_SERVICE("DomainService"),
    REPOSITORY("Repository"),
    CONTROLLER("Controller"),
    REST_CONTROLLER("RestController"),
    ENTITY("Entity"),
    VALUE_OBJECT("ValueObject"),
    EMBEDDABLE("Embeddable"),
    MAPPED_SUPERCLASS("MappedSuperclass"),
    EVENT_HANDLER("EventHandler"),
    CONFIGURATION("Configuration"),
    COMPONENT("Component"),
    ASPECT("Aspect"),
    FACTORY("Factory"),
    DTO("Dto"),
    EXCEPTION("Exception");

    private final String xml;

    Stereotype(String xml) { this.xml = xml; }

    public String xmlValue() { return xml; }
}
