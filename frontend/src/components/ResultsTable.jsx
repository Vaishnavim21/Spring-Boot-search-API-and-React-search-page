import { formatCategory, formatPrice } from '../format';

export default function ResultsTable({ items }) {
  return (
    <div className="table-responsive">
      <table className="table table-hover align-middle mb-0">
        <caption className="visually-hidden">Search results</caption>
        <thead>
          <tr>
            <th scope="col">ID</th>
            <th scope="col">Name</th>
            <th scope="col">Category</th>
            <th scope="col" className="text-end">
              Price
            </th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.id}>
              <td className="product-id">{item.id}</td>
              <th scope="row" className="fw-semibold">
                {item.name}
              </th>
              <td>{formatCategory(item.category)}</td>
              <td className="text-end price">{formatPrice(item.priceCents)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
