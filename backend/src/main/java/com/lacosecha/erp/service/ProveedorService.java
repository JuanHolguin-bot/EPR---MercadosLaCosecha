package com.lacosecha.erp.service;

import com.lacosecha.erp.dto.abastecimiento.ProductoProveedorRequest;
import com.lacosecha.erp.dto.abastecimiento.ProductoProveedorResponse;
import com.lacosecha.erp.dto.abastecimiento.ProveedorRequest;
import com.lacosecha.erp.dto.abastecimiento.ProveedorResponse;
import com.lacosecha.erp.exception.BusinessException;
import com.lacosecha.erp.exception.ResourceNotFoundException;
import com.lacosecha.erp.model.entity.Producto;
import com.lacosecha.erp.model.entity.ProductoProveedor;
import com.lacosecha.erp.model.entity.Proveedor;
import com.lacosecha.erp.repository.OrdenCompraRepository;
import com.lacosecha.erp.repository.ProductoProveedorRepository;
import com.lacosecha.erp.repository.ProductoRepository;
import com.lacosecha.erp.repository.ProveedorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
@Transactional
public class ProveedorService {

    private final ProveedorRepository proveedorRepository;
    private final ProductoProveedorRepository productoProveedorRepository;
    private final ProductoRepository productoRepository;
    private final OrdenCompraRepository ordenCompraRepository;

    public ProveedorService(ProveedorRepository proveedorRepository,
                            ProductoProveedorRepository productoProveedorRepository,
                            ProductoRepository productoRepository,
                            OrdenCompraRepository ordenCompraRepository) {
        this.proveedorRepository = proveedorRepository;
        this.productoProveedorRepository = productoProveedorRepository;
        this.productoRepository = productoRepository;
        this.ordenCompraRepository = ordenCompraRepository;
    }

    @Transactional(readOnly = true)
    public List<ProveedorResponse> listar(String busqueda) {
        String q = busqueda != null ? busqueda.trim() : "";
        List<Proveedor> proveedores = q.isEmpty()
                ? proveedorRepository.findAllByOrderByRazonSocialAsc()
                : proveedorRepository
                        .findByRazonSocialContainingIgnoreCaseOrNitContainingIgnoreCaseOrderByRazonSocialAsc(q, q);

        return proveedores.stream()
                .map(proveedor -> ProveedorResponse.fromEntity(
                        proveedor,
                        productoProveedorRepository.countByProveedorId(proveedor.getId())))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProveedorResponse obtener(Long id) {
        Proveedor proveedor = obtenerProveedor(id);
        return ProveedorResponse.fromEntity(
                proveedor,
                productoProveedorRepository.countByProveedorId(id));
    }

    public ProveedorResponse crear(ProveedorRequest request) {
        String nit = request.nit().trim();
        if (proveedorRepository.existsByNit(nit)) {
            throw new BusinessException("Ya existe un proveedor con ese NIT", HttpStatus.CONFLICT);
        }

        Proveedor proveedor = new Proveedor();
        aplicarDatos(proveedor, request, nit);

        return ProveedorResponse.fromEntity(proveedorRepository.save(proveedor), 0);
    }

    public ProveedorResponse actualizar(Long id, ProveedorRequest request) {
        Proveedor proveedor = obtenerProveedor(id);
        String nit = request.nit().trim();

        proveedorRepository.findByNit(nit)
                .filter(existente -> !existente.getId().equals(id))
                .ifPresent(existente -> {
                    throw new BusinessException("Ya existe otro proveedor con ese NIT", HttpStatus.CONFLICT);
                });

        aplicarDatos(proveedor, request, nit);

        return ProveedorResponse.fromEntity(
                proveedorRepository.save(proveedor),
                productoProveedorRepository.countByProveedorId(id));
    }

    public void eliminar(Long id) {
        Proveedor proveedor = obtenerProveedor(id);

        if (ordenCompraRepository.existsByProveedorId(id)) {
            throw new BusinessException(
                    "No se puede eliminar el proveedor porque tiene órdenes de compra asociadas",
                    HttpStatus.CONFLICT);
        }

        List<ProductoProveedor> asociaciones = productoProveedorRepository.findByProveedorId(id);
        productoProveedorRepository.deleteAll(asociaciones);
        proveedorRepository.delete(proveedor);
    }

    @Transactional(readOnly = true)
    public List<ProductoProveedorResponse> listarProductos(Long proveedorId) {
        obtenerProveedor(proveedorId);
        return productoProveedorRepository.findByProveedorIdOrderByProductoNombreAsc(proveedorId).stream()
                .map(ProductoProveedorResponse::fromEntity)
                .toList();
    }

    public ProductoProveedorResponse asociarProducto(Long proveedorId, ProductoProveedorRequest request) {
        Proveedor proveedor = obtenerProveedor(proveedorId);
        Producto producto = productoRepository.findById(request.productoId())
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado"));

        productoProveedorRepository.findByProveedorIdAndProductoId(proveedorId, producto.getId())
                .ifPresent(existente -> {
                    throw new BusinessException(
                            "El producto ya está asociado a este proveedor",
                            HttpStatus.CONFLICT);
                });

        ProductoProveedor asociacion = new ProductoProveedor();
        asociacion.setProveedor(proveedor);
        asociacion.setProducto(producto);
        asociacion.setPrecioCompra(request.precioCompra());
        asociacion.setTiempoEntregaPactadoDias(request.tiempoEntregaPactadoDias());

        return ProductoProveedorResponse.fromEntity(productoProveedorRepository.save(asociacion));
    }

    public ProductoProveedorResponse actualizarProducto(Long proveedorId,
                                                        Long productoId,
                                                        ProductoProveedorRequest request) {
        if (!Objects.equals(request.productoId(), productoId)) {
            throw new BusinessException("El producto del cuerpo no coincide con el de la ruta");
        }

        obtenerProveedor(proveedorId);
        ProductoProveedor asociacion = productoProveedorRepository
                .findByProveedorIdAndProductoId(proveedorId, productoId)
                .orElseThrow(() -> new ResourceNotFoundException("El producto no está asociado al proveedor"));

        asociacion.setPrecioCompra(request.precioCompra());
        asociacion.setTiempoEntregaPactadoDias(request.tiempoEntregaPactadoDias());

        return ProductoProveedorResponse.fromEntity(productoProveedorRepository.save(asociacion));
    }

    public void eliminarProducto(Long proveedorId, Long productoId) {
        obtenerProveedor(proveedorId);
        ProductoProveedor asociacion = productoProveedorRepository
                .findByProveedorIdAndProductoId(proveedorId, productoId)
                .orElseThrow(() -> new ResourceNotFoundException("El producto no está asociado al proveedor"));

        productoProveedorRepository.delete(asociacion);
    }

    private Proveedor obtenerProveedor(Long id) {
        return proveedorRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Proveedor no encontrado"));
    }

    private void aplicarDatos(Proveedor proveedor, ProveedorRequest request, String nit) {
        proveedor.setNit(nit);
        proveedor.setRazonSocial(request.razonSocial().trim());
        proveedor.setContactoNombre(normalizar(request.contactoNombre()));
        proveedor.setTelefono(normalizar(request.telefono()));
        proveedor.setEmail(normalizar(request.email()));
    }

    private String normalizar(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }
}
