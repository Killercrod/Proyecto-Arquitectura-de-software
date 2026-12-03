// import React;
import { useState } from 'react';
import './AdministrativeProducts.scss';
import { IoAddOutline, IoTrashOutline } from "react-icons/io5";
import { ProductRow } from './ProductRow';
import { ButtonApp } from '../../ButtonApp';
import { AdminSectionHeading } from '../../AdminSectionHeading';
import { Modal } from '../../Modal';
import { ProductModal } from '../../../features/ProductModal';

// api
import { useApi } from '../../../../hooks/useAPI';
import { getProducts, deleteProduct, deleteProducts } from '../../../../services/ProductService';
import { useMutation } from '../../../../hooks/useMutation';

import getProductImage from '../../../../utils/getProductImage';
import { useModalContext } from '../../../../context/ModalContext';
import type { Product } from '../../../../models';

type AdministrativeProductsProps = Record<string, never>;

const AdministrativeProducts = ({}: AdministrativeProductsProps) => {
	const { setState } = useModalContext();
	// null = the modal is in create mode
	const [selectedProduct, setSelectedProduct] = useState<Product | null>(null);
	// ids marcados con la casilla de cada fila
	const [selectedIds, setSelectedIds] = useState<Set<number>>(new Set());

	const { data: response, loading, error, fetch: refetchProducts } = useApi(
		getProducts,
		{ autoFetch: true }
	);

	const { mutate: removeProduct } = useMutation(deleteProduct);
	const { mutate: removeProducts } = useMutation(deleteProducts);

	const products = response?.data ?? [];
    console.log("imagen:   ", products[0] && getProductImage(products[0]));
	const isLoading = loading || (!response && !error);

	const openCreateModal = () => {
		setSelectedProduct(null);
		setState(true);
	};

	const openEditModal = (product: Product) => {
		setSelectedProduct(product);
		setState(true);
	};

	const handleDelete = async (product: Product) => {
		if (!window.confirm(`¿Eliminar "${product.name}"?`)) return;

		try {
			await removeProduct(product.id);
			void refetchProducts();
		} catch {
			// useMutation guarda el error
		}
	};

	const toggleSelected = (id: number) => {
		setSelectedIds((prev) => {
			const next = new Set(prev);
			if (next.has(id)) next.delete(id);
			else next.add(id);
			return next;
		});
	};

	const handleDeleteSelected = async () => {
		if (!window.confirm(`¿Eliminar ${selectedIds.size} producto(s) seleccionado(s)?`)) return;

		try {
			await removeProducts([...selectedIds]);
			setSelectedIds(new Set());
			void refetchProducts();
		} catch {
			window.alert('No se pudieron eliminar los productos seleccionados');
		}
	};

	return (
		<>
			<AdminSectionHeading
				panelType='Productos'
				tittleAdminSection='Los productos del sistema'
			/>

			<section className='administrative-products'>
				<div className='products-header'>
					<div className='introduction-section'>
						<h3 className='introduction-section__tittle'>Lista de productos</h3>
						<p className='introduction-section__text'>
							Consulta, edita o elimina las piezas del catálogo
						</p>
					</div>

					<div className='products-header__actions'>
						{selectedIds.size > 0 && (
							<ButtonApp
								icon={<IoTrashOutline />}
								buttonText={`Borrar seleccionados (${selectedIds.size})`}
								functionClick={() => void handleDeleteSelected()}
							/>
						)}
						<ButtonApp
							icon={<IoAddOutline />}
							buttonText='Nuevo producto'
							functionClick={openCreateModal}
						/>
					</div>
				</div>

				{isLoading && (
					<p className='administrative-products__status'>Cargando productos...</p>
				)}

				{error && (
					<p className='administrative-products__status' role='alert'>
						No se pudieron cargar los productos
					</p>
				)}

				{!isLoading && !error && products.length === 0 && (
					<p className='administrative-products__status'>Aún no hay productos registrados</p>
				)}

				{products.length > 0 && (
					<ul className='administrative-products__products-list'>
						{products.map((product) => (
							<ProductRow
								key={product.id}
								image={getProductImage(product)}
								name={product.name}
                                category={product.categoryName ?? 'Sin categoría'}
								description={product.description}
								price={Number(product.price)}
								stock={product.stock}
								onEdit={() => openEditModal(product)}
								onDelete={() => void handleDelete(product)}
								selected={selectedIds.has(product.id)}
								onToggleSelect={() => toggleSelected(product.id)}
							/>
						))}
					</ul>
				)}
			</section>

			<Modal>
				<ProductModal
					key={selectedProduct?.id ?? 'new'}
					product={selectedProduct}
					onSaved={() => void refetchProducts()}
				/>
			</Modal>
		</>
	);
};

export default AdministrativeProducts;


