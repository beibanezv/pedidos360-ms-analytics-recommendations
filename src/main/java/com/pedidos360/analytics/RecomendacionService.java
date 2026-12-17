package com.pedidos360.analytics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
class RecomendacionService {
  private final EventoRepository repository;
  private final CatalogoClient catalogo;

  RecomendacionService(EventoRepository repository, CatalogoClient catalogo) {
    this.repository = repository;
    this.catalogo = catalogo;
  }

  private static final int MAX_PRODUCTOS = 4;

  enum Criterio { CATEGORIA_RECIENTE, CATALOGO_GENERAL }

  record Seleccion(List<CatalogoClient.Producto> productos, Criterio criterio, String categoria) {}

  List<CatalogoClient.Producto> para(String usuario) {
    return seleccionar(usuario, false).productos();
  }

  Seleccion conContexto(String usuario) {
    return seleccionar(usuario, true);
  }

  private Seleccion seleccionar(String usuario, boolean completar) {
    var historial = repository.productosVistos(usuario);
    if (!completar && historial.isEmpty()) {
      return new Seleccion(List.of(), Criterio.CATALOGO_GENERAL, null);
    }

    var productos = catalogo.productos();
    var categorias = new HashMap<UUID, String>();
    for (var p : productos) if (p.categoria() != null) categorias.put(p.id(), p.categoria());
    String categoria = historial.stream().map(categorias::get).filter(Objects::nonNull).findFirst().orElse(null);

    var vistos = new HashSet<>(historial);
    var disponibles = productos.stream().filter(p -> p.stock() > 0 && !vistos.contains(p.id()))
        .sorted(Comparator.comparing(CatalogoClient.Producto::nombre, String.CASE_INSENSITIVE_ORDER)
            .thenComparing(CatalogoClient.Producto::id))
        .toList();
    var afines = disponibles.stream().filter(p -> categoria != null && categoria.equals(p.categoria()))
        .limit(MAX_PRODUCTOS).toList();
    Criterio criterio = afines.isEmpty() ? Criterio.CATALOGO_GENERAL : Criterio.CATEGORIA_RECIENTE;

    var seleccion = new ArrayList<>(afines);
    if (completar && seleccion.size() < MAX_PRODUCTOS) {
      disponibles.stream().filter(p -> !afines.contains(p))
          .limit(MAX_PRODUCTOS - seleccion.size()).forEach(seleccion::add);
    }
    return new Seleccion(List.copyOf(seleccion), criterio, afines.isEmpty() ? null : categoria);
  }
}
