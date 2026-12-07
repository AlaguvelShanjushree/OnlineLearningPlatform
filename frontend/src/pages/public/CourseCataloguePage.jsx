import React, { useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Search } from 'lucide-react';
import { catalogApi } from '../../services/platformService';
import CourseCard from '../../components/CourseCard';
import LoadingSpinner from '../../components/LoadingSpinner';
import EmptyState from '../../components/EmptyState';
import Pagination from '../../components/Pagination';
import { useToast } from '../../hooks/useToast';
import { extractApiError } from '../../utils/formatters';

export default function CourseCataloguePage() {
  const [searchParams] = useSearchParams();
  const { error } = useToast();

  const [courses, setCourses] = useState([]);
  const [pageInfo, setPageInfo] = useState(null);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  const [search, setSearch] = useState('');
  const [categoryId, setCategoryId] = useState(searchParams.get('categoryId') || '');
  const [maxPrice, setMaxPrice] = useState('');
  const [sort, setSort] = useState('id,asc');
  const [page, setPage] = useState(0);

  useEffect(() => {
    catalogApi.listPublicCategories().then(setCategories).catch(() => {});
  }, []);

  useEffect(() => {
    setLoading(true);
    const params = {
      status: 'ACTIVE',
      page,
      size: 9,
      sort,
      search: search.trim() || undefined,
      categoryId: categoryId || undefined,
      maxPrice: maxPrice || undefined
    };
    catalogApi.listCourses(params)
      .then((res) => {
        setCourses(res.content || []);
        setPageInfo(res.page || res);
      })
      .catch((err) => error(extractApiError(err, 'Failed to load courses')))
      .finally(() => setLoading(false));
  }, [page, sort, categoryId, maxPrice, search, error]);

  return (
    <div className="container" style={{ paddingTop: 34 }}>
      <div className="page-header">
        <div>
          <h1 className="page-title">Course Catalogue</h1>
          <p className="page-subtitle">Search, filter, and explore active courses from Oracle.</p>
        </div>
      </div>

      <div className="card filter-bar" style={{ marginBottom: 24 }}>
        <div style={{ position: 'relative', flex: '1 1 240px' }}>
          <Search size={16} style={{ position: 'absolute', left: 12, top: 13, color: 'var(--muted)' }} />
          <input
            type="text"
            className="form-control"
            style={{ paddingLeft: 36 }}
            placeholder="Search courses by title or description..."
            value={search}
            onChange={(e) => { setSearch(e.target.value); setPage(0); }}
          />
        </div>
        <select
          className="form-control"
          style={{ width: 'auto', minWidth: 180 }}
          value={categoryId}
          onChange={(e) => { setCategoryId(e.target.value); setPage(0); }}
        >
          <option value="">All Categories</option>
          {categories.map((c) => (
            <option key={c.id} value={c.id}>{c.name}</option>
          ))}
        </select>
        <input
          type="number"
          className="form-control"
          style={{ width: 150 }}
          placeholder="Max price (INR)"
          value={maxPrice}
          onChange={(e) => { setMaxPrice(e.target.value); setPage(0); }}
        />
        <select
          className="form-control"
          style={{ width: 'auto', minWidth: 165 }}
          value={sort}
          onChange={(e) => setSort(e.target.value)}
        >
          <option value="id,asc">Default Order</option>
          <option value="price,asc">Price: Low to High</option>
          <option value="price,desc">Price: High to Low</option>
          <option value="title,asc">Title: A–Z</option>
        </select>
      </div>

      {loading ? (
        <LoadingSpinner label="Searching courses..." />
      ) : courses.length === 0 ? (
        <EmptyState
          title="No matching courses"
          message="Try clearing your search or price filters."
          action={
            <button
              type="button"
              className="btn btn-outline btn-sm"
              onClick={() => { setSearch(''); setCategoryId(''); setMaxPrice(''); setPage(0); }}
            >
              Reset Filters
            </button>
          }
        />
      ) : (
        <>
          <div className="grid-3">
            {courses.map((course) => (
              <CourseCard key={course.id} course={course} />
            ))}
          </div>
          <Pagination pageInfo={pageInfo} page={page} onPageChange={setPage} />
        </>
      )}
    </div>
  );
}
