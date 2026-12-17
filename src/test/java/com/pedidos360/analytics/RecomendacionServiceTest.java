package com.pedidos360.analytics;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

class RecomendacionServiceTest {
  @Test
  void recomiendaLaCategoriaRecienteSinRepetirVisitadosNiAgotados() {
    var visitado = producto("Primero", "vinilo", 4);
    var viejo = producto("Visto antes", "tornamesa", 4);
    var afin = producto("Otro vinilo", "vinilo", 9);
    var sinStock = producto("Agotado", "vinilo", 0);
    var otraCategoria = producto("Otro equipo", "tornamesa", 9);
    var repository = Mockito.mock(EventoRepository.class);
    var catalogo = Mockito.mock(CatalogoClient.class);
    when(repository.productosVistos("a")).thenReturn(List.of(visitado.id(), viejo.id()));
    when(repository.productosVistos("b")).thenReturn(List.of(viejo.id()));
    when(catalogo.productos()).thenReturn(List.of(visitado, viejo, afin, sinStock, otraCategoria));
    var servicio = new RecomendacionService(repository, catalogo);

    assertThat(servicio.para("a")).containsExactly(afin);
    assertThat(servicio.para("b")).containsExactly(otraCategoria);
    assertThat(servicio.para("nuevo")).isEmpty();
  }

  @Test
  void explicaLaAfinidadYCompletaConProductosDisponibles() {
    var visitado = producto("Consultado", "vinilo", 2);
    var agotado = producto("Agotado", "vinilo", 0);
    var afin = producto("Vinilo nuevo", "vinilo", 2);
    var general = producto("Equipo", "tornamesa", 2);
    var repository = Mockito.mock(EventoRepository.class);
    var catalogo = Mockito.mock(CatalogoClient.class);
    when(repository.productosVistos("a")).thenReturn(List.of(visitado.id()));
    when(catalogo.productos()).thenReturn(List.of(visitado, agotado, general, afin));
    var servicio = new RecomendacionService(repository, catalogo);

    var seleccion = servicio.conContexto("a");
    assertThat(seleccion.criterio()).isEqualTo(RecomendacionService.Criterio.CATEGORIA_RECIENTE);
    assertThat(seleccion.categoria()).isEqualTo("vinilo");
    assertThat(seleccion.productos()).containsExactly(afin, general);

    var nueva = servicio.conContexto("nuevo");
    assertThat(nueva.criterio()).isEqualTo(RecomendacionService.Criterio.CATALOGO_GENERAL);
    assertThat(nueva.categoria()).isNull();
    assertThat(nueva.productos()).containsExactly(visitado, general, afin);
  }

  private static CatalogoClient.Producto producto(String nombre, String categoria, int stock) {
    return new CatalogoClient.Producto(UUID.randomUUID(), nombre, "Artista", categoria, 18990L, stock, null);
  }
}
