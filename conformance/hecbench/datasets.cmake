# Runtime data HeCBench does not ship: its READMEs link to these downloads instead (ECLgraph,
# SuiteSparse, LIBSVM, word2vec). Entries are
#   name|url|sha256|size|filename|destinations|unpack
# where destinations are comma-separated paths relative to the HeCBench source; unpack runs the
# archive through hecbench_unpack_data (0 for a plain file).
set(hecbench_datasets
  "text8|https://mattmahoney.net/dc/text8.zip|a6640522afe85d1963ad56c05b0ede0a0c000dddc9671758a6cc09b7a38e5232|31344016|text8.zip|src/word2vec-cuda/text8.zip|1"
  "tem27623|https://suitesparse-collection-website.herokuapp.com/MM/Guettel/TEM27623.tar.gz|960b358f624de9950ddcd8eab9119e675f489db8c93c5f338cb038822a706c51|6164486|TEM27623.tar.gz|src/bicgstab-cuda/TEM27623.tar.gz|1"
  "gisette|https://www.csie.ntu.edu.tw/~cjlin/libsvmtools/datasets/binary/gisette_scale.bz2|26d95cd35c9c51d1b25f5741dc95c0482278aab85a90f1920aa6152616b23d41|21902461|gisette_scale.bz2|src/gd-cuda/gisette_scale.bz2,src/kmc-cuda/gisette_scale.bz2|1"
  "delaunay_n24|https://userweb.cs.txstate.edu/~burtscher/research/ECLgraph/delaunay_n24.egr|f83a2a13804af152bbae3ef1a776e99b39039073ba3629b34e892e19dc7937eb|469761684|delaunay_n24.egr|src/cc-cuda/delaunay_n24.egr|0")
