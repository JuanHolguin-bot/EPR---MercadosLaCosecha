package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.inventario.CategoriaRequest;
import com.lacosecha.erp.dto.inventario.CategoriaResponse;
import com.lacosecha.erp.dto.inventario.ProductoRequest;
import com.lacosecha.erp.dto.inventario.ProductoResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.Categoria;
import com.lacosecha.erp.model.entity.Producto;
import com.lacosecha.erp.repository.CategoriaRepository;
import com.lacosecha.erp.repository.InventarioSucursalRepository;
import com.lacosecha.erp.repository.ProductoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CatalogoService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final InventarioSucursalRepository inventarioSucursalRepository;

    public CatalogoService(CategoriaRepository categoriaRepository,
                           ProductoRepository productoRepository,
                           InventarioSucursalRepository inventarioSucursalRepository) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.inventarioSucursalRepository = inventarioSucursalRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoriaResponse> listarCategorias() {
        return categoriaRepository.findAll(Sort.by(Sort.Direction.ASC, "nombre")).stream()
                .map(CategoriaResponse::fromEntity)
                .toList();
    }

    public CategoriaResponse crearCategoria(CategoriaRequest request) {
        String nombre = request.nombre().trim();
        categoriaRepository.findByNombre(nombre).ifPresent(existing -> {
            throw new BusinessException("Ya existe una categoría con ese nombre", HttpStatus.CONFLICT);
        });

        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        categoria.setDescripcion(request.descripcion() != null ? request.descripcion().trim() : null);

        return CategoriaResponse.fromEntity(categoriaRepository.save(categoria));
    }

    public CategoriaResponse actualizarCategoria(Long id, CategoriaRequest request) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));

        String nombre = request.nombre().trim();
        categoriaRepository.findByNombre(nombre)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new BusinessException("Ya existe otra categoría con ese nombre", HttpStatus.CONFLICT);
                });

        categoria.setNombre(nombre);
        categoria.setDescripcion(request.descripcion() != null ? request.descripcion().trim() : null);

        return CategoriaResponse.fromEntity(categoriaRepository.save(categoria));
    }

    public void eliminarCategoria(Long id) {
        Categoria categoria = categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));

        if (productoRepository.existsByCategoriaId(id)) {
            throw new BusinessException("No se puede eliminar la categoría porque tiene productos asociados", HttpStatus.CONFLICT);
        }

        categoriaRepository.delete(categoria);
    }

    @Transactional(readOnly = true)
    public List<ProductoResponse> listarProductos(Long categoriaId, String busqueda) {
        String q = busqueda != null ? busqueda.trim() : "";
        List<Producto> productos;
        if (categoriaId != null && !q.isEmpty()) {
            productos = productoRepository.findByCategoriaIdAndNombreContainingIgnoreCase(categoriaId, q);
        } else if (categoriaId != null) {
            productos = productoRepository.findByCategoriaId(categoriaId);
        } else if (!q.isEmpty()) {
            productos = productoRepository.findByNombreContainingIgnoreCase(q);
        } else {
            productos = productoRepository.findAllByOrderByNombreAsc();
        }
        return productos.stream().map(ProductoResponse::fromEntity).toList();
    }

    @Transactional(readOnly = true)
    public ProductoResponse obtenerProducto(Long id) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        return ProductoResponse.fromEntity(producto);
    }

    public ProductoResponse crearProducto(ProductoRequest request) {
        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));

        Producto producto = new Producto();
        aplicarDatosProducto(producto, request, categoria);

        return ProductoResponse.fromEntity(productoRepository.save(producto));
    }

    public ProductoResponse actualizarProducto(Long id, ProductoRequest request) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));
        Categoria categoria = categoriaRepository.findById(request.categoriaId())
                .orElseThrow(() -> new ResourceNotFoundException("Categoría no encontrada"));

        aplicarDatosProducto(producto, request, categoria);

        return ProductoResponse.fromEntity(productoRepository.save(producto));
    }

    public void eliminarProducto(Long id) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        if (inventarioSucursalRepository.existsByProductoId(id)) {
            throw new BusinessException("No se puede eliminar el producto porque tiene inventario registrado en sucursales", HttpStatus.CONFLICT);
        }

        productoRepository.delete(producto);
    }

    private void aplicarDatosProducto(Producto producto, ProductoRequest request, Categoria categoria) {
        producto.setNombre(request.nombre().trim());
        producto.setDescripcion(request.descripcion() != null ? request.descripcion().trim() : null);
        producto.setCategoria(categoria);
        producto.setUnidadMedida(request.unidadMedida().trim());
        producto.setPrecioVenta(request.precioVenta());
        producto.setPerecedero(request.perecedero());
    }
}
