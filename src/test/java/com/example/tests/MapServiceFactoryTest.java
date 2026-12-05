package com.example.tests;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.example.maps.MapService;
import com.example.maps.MapServiceFactory;
import com.example.maps.MapServiceImplementation;
import org.junit.jupiter.api.Test;

class MapServiceFactoryTest {

  @Test
  void factoryShouldReturnMapServiceImplementation() {

    MapService service = MapServiceFactory.getMapService();

    assertNotNull(service);

    assertInstanceOf(MapServiceImplementation.class, service);
  }
}
